package br.gov.sifap.payment.service;

import br.gov.sifap.payment.domain.Payment;
import br.gov.sifap.payment.domain.PaymentStatus;
import br.gov.sifap.payment.domain.PayrollRun;
import br.gov.sifap.payment.repository.PaymentRepository;
import br.gov.sifap.payment.repository.PayrollRunRepository;
import br.gov.sifap.payment.spi.BeneficiaryQuery;
import br.gov.sifap.payment.events.PaymentGenerated;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Orchestrates single-payment calculation and payroll runs.
 * Implements FR-003, FR-007/008/009, FR-010/011/014/015.
 * Uses BenefitCalculationService and DeductionService as the single source of truth (ADR-002).
 *
 * source_legacy: CALCBENF.NSN (single calc), BATCHPGT.NSN (payroll)
 */
@Service
public class PaymentService {

    private final BenefitCalculationService calcSvc;
    private final DeductionService deductionSvc;
    private final PaymentRepository paymentRepo;
    private final PayrollRunRepository payrollRunRepo;
    private final BeneficiaryQuery beneficiaryQuery;
    private final ApplicationEventPublisher events;

    public PaymentService(BenefitCalculationService calcSvc,
                          DeductionService deductionSvc,
                          PaymentRepository paymentRepo,
                          PayrollRunRepository payrollRunRepo,
                          BeneficiaryQuery beneficiaryQuery,
                          ApplicationEventPublisher events) {
        this.calcSvc = calcSvc;
        this.deductionSvc = deductionSvc;
        this.paymentRepo = paymentRepo;
        this.payrollRunRepo = payrollRunRepo;
        this.beneficiaryQuery = beneficiaryQuery;
        this.events = events;
    }

    /**
     * Calculates and persists a payment for one beneficiary.
     * Rejects if a payroll run for the competence is currently RUNNING (FR-015).
     * Idempotent: returns existing payment if (cpf, competence) already exists (FR-011).
     *
     * source_legacy: CALCBENF.NSN#L148 (FIND), #L225 (calc), #L286 (STORE)
     */
    @Transactional
    public Payment calculateBenefit(String cpf, int competence) {
        // FR-015: reject if payroll is running
        enforceNoRunningPayroll(competence);

        // Idempotency: return existing if already calculated
        Optional<Payment> existing = paymentRepo.findByCpfAndCompetence(cpf, competence);
        if (existing.isPresent()) return existing.get();

        // Load beneficiary + program
        var benef = beneficiaryQuery.findByCpf(cpf)
                .orElseThrow(() -> new IllegalArgumentException("Beneficiary not found: " + cpf));
        calcSvc.validateActive(benef.status()); // FR-003

        var program = beneficiaryQuery.getProgram(benef.programCode())
                .orElseThrow(() -> new IllegalArgumentException("Program not found: " + benef.programCode()));

        // Calculate gross (FR-001/002/006/007)
        int month = competence % 100;
        boolean isDecember = month == 12;

        var gross = calcSvc.calculateGross(
                program.baseValue(), program.adjustmentFactor(),
                benef.regionCode(), benef.dependents(), benef.familyIncome(),
                30 // age: TODO wire from beneficiary view when available
        );

        BigDecimal bonus = BigDecimal.ZERO;
        String paymentType = "N";
        if (isDecember) {
            // FR-007: add 13th salary
            var thirteenth = calcSvc.calculate13th(program.baseValue(),
                    benef.regionCode(), 30);
            gross = gross.add(thirteenth);
            paymentType = "D";
            // FR-008: add bonus for assistencial programs
            bonus = calcSvc.calculateBonus(gross, program.type());
            gross = gross.add(bonus);
        }

        // FR-004/005/006: apply deductions via DeductionService (T026 — use PE group lines)
        // Build deduction lines from beneficiary PE group (loaded via BeneficiaryQuery)
        // source_legacy: CALCDSCT.NSN#L108 (FIND BENEFICIARIO-V WITH CPF), #L118 (FOR loop)
        var deductionLines = buildDeductionLines(benef);
        var deductionResult = deductionSvc.apply(cpf, gross, deductionLines);
        var netAmount = calcSvc.truncate(gross.subtract(deductionResult.totalApplied()));
        // FR-009: floor at zero
        if (netAmount.compareTo(java.math.BigDecimal.ZERO) < 0) netAmount = java.math.BigDecimal.ZERO;

        var payment = Payment.create(cpf, benef.programCode(), competence,
                gross, deductionResult.totalApplied(), netAmount, paymentType, bonus);

        deductionResult.lines().forEach(payment::addDeduction);

        var saved = paymentRepo.save(payment);

        // FR-005: publish trimming event if deductions were capped (ADR-003)
        deductionSvc.notifyTrimIfNeeded(
                saved.getId(), cpf,
                deductionResult.totalRequested(), deductionResult.totalApplied());

        // Publish payment generated audit event (ADR-003)
        events.publishEvent(new PaymentGenerated(
                saved.getId(), cpf, competence, gross, netAmount, paymentType));

        return saved;
    }

    /**
     * Builds DeductionLine list from the beneficiary view PE group.
     * Today BeneficiaryView does not expose deduction items (that requires the full
     * beneficiary feature). Returns empty list until that feature is wired.
     * source_legacy: CALCDSCT.NSN#L108 (FIND BENEFICIARIO-V pe group iteration)
     * T026.
     */
    private java.util.List<DeductionService.DeductionLine> buildDeductionLines(
            BeneficiaryQuery.BeneficiaryView benef) {
        // TODO: when BeneficiaryView exposes deduction items, map them here.
        // Each item in the PE group becomes a DeductionLine(type, amount).
        return java.util.List.of();
    }

    public List<Payment> getHistory(String cpf) {
        return paymentRepo.findByCpfOrderByCompetenceDesc(cpf);
    }

    public void transitionStatus(Payment payment, PaymentStatus next) {
        payment.transitionTo(next);
        paymentRepo.save(payment);
    }

    private void enforceNoRunningPayroll(int competence) {
        payrollRunRepo.findByCompetenceAndStatus(competence, PayrollRun.Status.RUNNING)
                .ifPresent(run -> {
                    throw new PayrollRunningException(
                            "Payroll is currently running for competence %d".formatted(competence));
                });
    }
}
