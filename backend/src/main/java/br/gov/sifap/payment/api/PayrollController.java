package br.gov.sifap.payment.api;

import br.gov.sifap.payment.service.PayrollService;
import br.gov.sifap.payment.service.PayrollRunningException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for monthly payroll runs.
 * source_legacy: contracts/payment-api.yaml · T035.
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "payroll", description = "Monthly payroll processing")
public class PayrollController {

    private final PayrollService payrollService;

    public PayrollController(PayrollService payrollService) {
        this.payrollService = payrollService;
    }

    /**
     * POST /api/v1/payroll/runs
     * FR-010, FR-011, FR-015. Returns 409 if payroll is already running.
     */
    @PostMapping("/payroll/runs")
    @Operation(summary = "Execute monthly payroll (idempotent per competence)")
    public ResponseEntity<?> run(@Valid @RequestBody PayrollRunRequest request) {
        try {
            var result = payrollService.runMonthlyPayroll(request.competence());
            return ResponseEntity.accepted().body(result);
        } catch (PayrollRunningException e) {
            return ResponseEntity.status(409).body(e.getMessage());
        }
    }

    public record PayrollRunRequest(@NotNull Integer competence) {}
}
