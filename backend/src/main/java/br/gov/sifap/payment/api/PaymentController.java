package br.gov.sifap.payment.api;

import br.gov.sifap.payment.domain.Payment;
import br.gov.sifap.payment.service.PaymentService;
import br.gov.sifap.payment.service.PayrollRunningException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * REST controller for payment calculation and history.
 *
 * source_legacy: contracts/payment-api.yaml · T020/T021
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "payment", description = "Benefit calculation and payment history")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /**
     * POST /api/v1/payments/calculate
     * FR-001..009. Returns 409 if payroll is running for the competence (FR-015).
     */
    @PostMapping("/payments/calculate")
    @Operation(summary = "Calculate benefit for a beneficiary")
    public ResponseEntity<?> calculate(@Valid @RequestBody CalculateRequest request) {
        try {
            var payment = paymentService.calculateBenefit(request.cpf(), request.competence());
            return ResponseEntity.ok(toView(payment));
        } catch (PayrollRunningException e) {
            return ResponseEntity.status(409).body(e.getMessage());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.unprocessableEntity().body(e.getMessage());
        } catch (IllegalStateException e) {
            return ResponseEntity.unprocessableEntity().body(e.getMessage());
        }
    }

    /**
     * GET /api/v1/payments?cpf=
     * REQ-SEC-001: CPF masked in response.
     */
    @GetMapping("/payments")
    @Operation(summary = "Payment history for a beneficiary")
    public List<PaymentView> history(@NotBlank @RequestParam String cpf) {
        return paymentService.getHistory(cpf).stream().map(this::toView).toList();
    }

    // --- DTOs ---

    public record CalculateRequest(
            @NotBlank String cpf,
            @NotNull Integer competence
    ) {}

    public record PaymentView(
            UUID id,
            String cpf,        // masked — REQ-SEC-001
            int competence,
            BigDecimal grossAmount,
            BigDecimal deductionAmount,
            BigDecimal netAmount,
            String paymentType,
            String status
    ) {}

    private PaymentView toView(Payment p) {
        return new PaymentView(
                p.getId(),
                maskCpf(p.getCpf()),  // REQ-SEC-001
                p.getCompetence(),
                p.getGrossAmount(),
                p.getDeductionAmount(),
                p.getNetAmount(),
                p.getPaymentType(),
                p.getStatus().name()
        );
    }

    /** Masks CPF as ***.***.NNN-DD (last 5 digits visible). */
    private String maskCpf(String cpf) {
        if (cpf == null || cpf.length() < 5) return "***";
        return "***.***.%s-%s".formatted(cpf.substring(6, 9), cpf.substring(9));
    }
}
