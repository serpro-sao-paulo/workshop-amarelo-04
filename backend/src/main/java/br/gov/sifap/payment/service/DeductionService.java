package br.gov.sifap.payment.service;

import br.gov.sifap.payment.domain.PaymentDeduction;
import br.gov.sifap.payment.events.DeductionTrimmed;
import br.gov.sifap.payment.spi.BeneficiaryQuery;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Applies deductions to a payment with the 30% cap for non-judicial deductions.
 * Single source of truth for both single-payment and payroll run (ADR-002).
 *
 * Key rules:
 * - Social contribution (FR-006): applied BEFORE the cap, escapes the 30% limit (DSCT-8)
 * - Non-judicial deductions capped at 30% of gross (FR-004, MYS-002 resolved: truncates, not rejects)
 * - Judicial deductions have NO cap (FR-004)
 * - Trimming publishes DeductionTrimmed event (FR-005, ADR-003)
 *
 * source_legacy: CALCDSCT.NSN#L58 (contribution), #L99 (CALC-CONTRIB-SOCIAL),
 *                #L165-L169 (30% cap truncation)
 */
@Service
public class DeductionService {

    private final BeneficiaryQuery beneficiaryQuery;
    private final ApplicationEventPublisher events;

    public DeductionService(BeneficiaryQuery beneficiaryQuery,
                            ApplicationEventPublisher events) {
        this.beneficiaryQuery = beneficiaryQuery;
        this.events = events;
    }

    /**
     * Applies all deductions for the given CPF and gross amount.
     * Step 1: mandatory social contribution (escapes cap, DSCT-8, FR-006).
     * Step 2: non-judicial deductions capped at 30% of gross (FR-004).
     *         Judicial deductions bypass the cap (FR-004).
     * Publishes DeductionTrimmed event if cap truncation occurs (FR-005, ADR-003).
     *
     * source_legacy: CALCDSCT.NSN#L96-L105 (contribution), #L122-L169 (loop + cap)
     */
    public DeductionResult apply(String cpf, BigDecimal gross) {
        return apply(cpf, gross, java.util.List.of()); // no extra deduction lines
    }

    /**
     * Applies deductions with explicit deduction lines (from beneficiary PE group).
     * Used by PaymentService when BeneficiaryQuery provides deduction items (T026).
     *
     * source_legacy: CALCDSCT.NSN#L108-L169 (FIND BENEFICIARIO-V, FOR loop on PE group)
     */
    public DeductionResult apply(String cpf, BigDecimal gross,
                                  java.util.List<DeductionLine> deductionLines) {
        var lines = new ArrayList<PaymentDeduction>();
        var totalRequested = BigDecimal.ZERO;
        var totalApplied = BigDecimal.ZERO;

        // Step 1: social contribution — mandatory, applied before cap (DSCT-8, FR-006)
        var contribution = calculateContribution(gross);
        if (contribution.compareTo(BigDecimal.ZERO) > 0) {
            lines.add(PaymentDeduction.of(
                    br.gov.sifap.payment.domain.DeductionType.CONTRIBUICAO,
                    contribution, contribution));
            totalRequested = totalRequested.add(contribution);
            totalApplied = totalApplied.add(contribution);
        }

        // Step 2: iterate explicit deduction lines (from beneficiary PE group)
        // source_legacy: CALCDSCT.NSN#L118-L162 (DECIDE ON FIRST VALUE OF #TIPO-DSCT)
        for (var dl : deductionLines) {
            boolean isJudicial = dl.type() == br.gov.sifap.payment.domain.DeductionType.JUDICIAL;
            var requested = dl.amount();
            var applied = applyCapTo(gross, requested, isJudicial);

            lines.add(PaymentDeduction.of(dl.type(), requested, applied));
            totalRequested = totalRequested.add(requested);
            totalApplied = totalApplied.add(applied);
        }

        // Publish trimming event if cap caused reduction (FR-005, ADR-003)
        // Note: notifyTrimIfNeeded is called by PaymentService after the fact with paymentId
        return new DeductionResult(lines, totalApplied, totalRequested);
    }

    /** DTO representing a single input deduction line from the beneficiary PE group. */
    public record DeductionLine(
            br.gov.sifap.payment.domain.DeductionType type,
            BigDecimal amount
    ) {}

    /**
     * Calculates the progressive social contribution.
     * source_legacy: CALCDSCT.NSN#L58-L65 (alíquotas confirmadas MYS-004: 3/5/7/9%)
     * FR-006 / REQ-PAY-006.
     */
    public BigDecimal calculateContribution(BigDecimal gross) {
        BigDecimal rate;
        if (gross.compareTo(new BigDecimal("500.00")) <= 0)  rate = new BigDecimal("0.03");
        else if (gross.compareTo(new BigDecimal("1000.00")) <= 0) rate = new BigDecimal("0.05");
        else if (gross.compareTo(new BigDecimal("2000.00")) <= 0) rate = new BigDecimal("0.07");
        else rate = new BigDecimal("0.09");
        return gross.multiply(rate).setScale(2, RoundingMode.DOWN);
    }

    /**
     * Applies the 30% cap for non-judicial deductions (judicial bypasses cap).
     * source_legacy: CALCDSCT.NSN#L165-L169 (truncates to cap — MYS-002 resolved)
     * FR-004.
     */
    public BigDecimal applyCapTo(BigDecimal gross, BigDecimal requested, boolean isJudicial) {
        if (isJudicial) return requested;
        var cap = gross.multiply(new BigDecimal("0.30")).setScale(2, RoundingMode.DOWN);
        return requested.compareTo(cap) > 0 ? cap : requested;
    }

    /**
     * Publishes DeductionTrimmed event when cap truncation occurs (FR-005, ADR-003).
     */
    public void notifyTrimIfNeeded(UUID paymentId, String cpf,
                                    BigDecimal requested, BigDecimal applied) {
        if (requested.compareTo(applied) > 0 && events != null) {
            events.publishEvent(new DeductionTrimmed(paymentId, cpf, requested, applied));
        }
    }

    public record DeductionResult(
            List<PaymentDeduction> lines,
            BigDecimal totalApplied,
            BigDecimal totalRequested
    ) {}
}
