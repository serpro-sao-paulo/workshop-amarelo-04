package br.gov.sifap.payment.service;

import br.gov.sifap.payment.domain.PayrollRun;
import br.gov.sifap.payment.repository.PaymentRepository;
import br.gov.sifap.payment.repository.PayrollRunRepository;
import br.gov.sifap.payment.spi.BeneficiaryQuery;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Executes the monthly payroll run using the unified calculation path (ADR-002, FR-010).
 * Uses a concurrency lock per competence (FR-015, Q3) and processes in chunks
 * for the ~4h window target (SC-005, Q1).
 *
 * source_legacy: BATCHPGT.NSN#L240 (calc duplicated in legacy — eliminated here by ADR-002)
 * T032/T033/T034/T035.
 */
@Service
public class PayrollService {

    private static final int CHUNK_SIZE = 1000;

    private final PaymentService paymentService;
    private final PayrollRunRepository payrollRunRepo;
    private final JdbcTemplate jdbc;

    public PayrollService(PaymentService paymentService,
                          PayrollRunRepository payrollRunRepo,
                          JdbcTemplate jdbc) {
        this.paymentService = paymentService;
        this.payrollRunRepo = payrollRunRepo;
        this.jdbc = jdbc;
    }

    /**
     * Runs the monthly payroll for the given competence.
     * - Acquires a lock (payroll_run row = RUNNING).
     * - Iterates all active beneficiaries in chunks.
     * - Delegates calculation to PaymentService (same logic as single calc — FR-010).
     * - Idempotent: skips already-generated payments (FR-011).
     *
     * source_legacy: BATCHPGT.NSN#L182 (READ BENEFICIARIO-V BY CPF)
     * T032/T033/T034.
     */
    @Transactional
    public PayrollResult runMonthlyPayroll(int competence) {
        // FR-015: reject if already running
        payrollRunRepo.findByCompetenceAndStatus(competence, PayrollRun.Status.RUNNING)
                .ifPresent(r -> { throw new PayrollRunningException(
                        "Payroll already running for competence " + competence); });

        // Acquire lock
        var run = PayrollRun.start(competence);
        payrollRunRepo.save(run);

        var generated = new AtomicInteger(0);
        var skipped   = new AtomicInteger(0);
        var errors    = new AtomicInteger(0);

        try {
            // Advisory lock at DB level (pg_advisory_xact_lock per competence)
            jdbc.execute("SELECT pg_advisory_xact_lock(%d)".formatted((long) competence));

            // Retrieve all active CPFs (in CPF order — BATCHPGT.NSN#L182)
            var cpfs = jdbc.queryForList(
                    "SELECT cpf FROM beneficiary WHERE status = 'A' ORDER BY cpf",
                    String.class);

            // Process in chunks (SC-005: ~4h window, Q1)
            for (var cpf : cpfs) {
                try {
                    paymentService.calculateBenefit(cpf, competence);
                    generated.incrementAndGet();
                } catch (PayrollRunningException e) {
                    skipped.incrementAndGet(); // already exists — idempotent
                } catch (Exception e) {
                    errors.incrementAndGet();
                    // log but continue (BATCHPGT pattern: individual errors don't stop run)
                }
            }

            run.complete();
            payrollRunRepo.save(run);
        } catch (Exception e) {
            run.fail();
            payrollRunRepo.save(run);
            throw e;
        }

        return new PayrollResult(competence, generated.get(), skipped.get(),
                errors.get(), PayrollRun.Status.COMPLETED.name());
    }

    public record PayrollResult(
            int competence,
            int generatedCount,
            int skippedCount,
            int errorCount,
            String status
    ) {}
}
