package br.gov.sifap.payment.service;

import br.gov.sifap.payment.domain.PaymentCorrection;
import br.gov.sifap.payment.repository.MonetaryIndexRepository;
import br.gov.sifap.payment.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Applies retroactive IPCA correction to payments.
 * source_legacy: CALCCORR.NSN#L128 (correction logic), MYS-003 (IPCA table externalised).
 * FR-012/013.
 * T039.
 */
@Service
public class CorrectionService {

    private final PaymentRepository paymentRepo;
    private final MonetaryIndexRepository indexRepo;

    public CorrectionService(PaymentRepository paymentRepo,
                             MonetaryIndexRepository indexRepo) {
        this.paymentRepo = paymentRepo;
        this.indexRepo = indexRepo;
    }

    /**
     * Applies IPCA correction for a beneficiary over a period.
     * - Only corrects records not yet corrected (FR-012: idempotency flag).
     * - Only when the corrected amount is strictly greater than the original (FR-012).
     * - Fails explicitly if no index exists for a competence (FR-013 / MYS-003).
     *
     * source_legacy: CALCCORR.NSN#L128 (READ/UPDATE pattern), #L149 (CALC-INDICE-ACUM)
     */
    @Transactional
    public CorrectionResult applyRetroactiveCorrection(String cpf, int periodStart, int periodEnd) {
        if (periodStart > periodEnd) {
            throw new IllegalArgumentException(
                    "periodStart must be <= periodEnd (CALCCORR.NSN#L118)");
        }

        var payments = paymentRepo.findUncorrectedInPeriod(cpf, periodStart, periodEnd);
        int corrected = 0;
        BigDecimal total = BigDecimal.ZERO;

        for (var payment : payments) {
            int comp = payment.getCompetence();
            // FR-013: fail explicitly if no index — source_legacy: [GREENFIELD] fix for MYS-003
            var index = indexRepo.findById(comp)
                    .orElseThrow(() -> new MissingMonetaryIndexException(
                            "No IPCA index for competence %d (FR-013)".formatted(comp)));

            var accumulatedIndex = BigDecimal.ONE.add(index.getIpcaRate());
            var correctedAmount = payment.getGrossAmount()
                    .multiply(accumulatedIndex)
                    .setScale(2, RoundingMode.DOWN);

            var diff = correctedAmount.subtract(payment.getGrossAmount());
            if (diff.compareTo(BigDecimal.ZERO) <= 0) continue; // FR-012: only if positive

            payment.addCorrection(PaymentCorrection.of(correctedAmount, accumulatedIndex));
            paymentRepo.save(payment);
            total = total.add(diff);
            corrected++;
        }

        return new CorrectionResult(corrected, total);
    }

    public record CorrectionResult(int correctedCount, BigDecimal totalCorrected) {}
}
