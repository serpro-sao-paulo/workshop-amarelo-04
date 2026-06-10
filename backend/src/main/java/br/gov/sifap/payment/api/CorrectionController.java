package br.gov.sifap.payment.api;

import br.gov.sifap.payment.service.CorrectionService;
import br.gov.sifap.payment.service.MissingMonetaryIndexException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for retroactive IPCA correction.
 * source_legacy: CALCCORR.NSN · T040.
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "correction", description = "Retroactive IPCA correction")
public class CorrectionController {

    private final CorrectionService correctionService;

    public CorrectionController(CorrectionService correctionService) {
        this.correctionService = correctionService;
    }

    /**
     * POST /api/v1/payments/corrections
     * FR-012/013. Returns 422 if no IPCA index for a competence.
     */
    @PostMapping("/payments/corrections")
    @Operation(summary = "Apply retroactive IPCA correction")
    public ResponseEntity<?> correct(@Valid @RequestBody CorrectionRequest request) {
        try {
            var result = correctionService.applyRetroactiveCorrection(
                    request.cpf(), request.periodStart(), request.periodEnd());
            return ResponseEntity.ok(result);
        } catch (MissingMonetaryIndexException e) {
            return ResponseEntity.unprocessableEntity().body(e.getMessage());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.unprocessableEntity().body(e.getMessage());
        }
    }

    public record CorrectionRequest(
            @NotBlank String cpf,
            @NotNull Integer periodStart,
            @NotNull Integer periodEnd
    ) {}
}
