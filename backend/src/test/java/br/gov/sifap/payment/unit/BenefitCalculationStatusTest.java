package br.gov.sifap.payment.unit;

import br.gov.sifap.payment.service.BenefitCalculationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Verifies that benefit calculation rejects inactive beneficiaries (FR-003).
 * TDD test written before BenefitCalculationService.validateActive().
 *
 * source_legacy: CALCBENF.NSN#L160 (status != 'A' → ESCAPE ROUTINE)
 * T017.
 */
@DisplayName("BenefitCalculationService — Status Validation (FR-003)")
class BenefitCalculationStatusTest {

    private final BenefitCalculationService svc = new BenefitCalculationService();

    @Test
    @DisplayName("Active beneficiary ('A') passes validation — REQ-PAY-003")
    void activePassesValidation() {
        // No exception expected
        svc.validateActive("A");
    }

    @Test
    @DisplayName("Suspended beneficiary ('S') is rejected — CALCBENF.NSN#L160")
    void suspendedIsRejected() {
        assertThatThrownBy(() -> svc.validateActive("S"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not active");
    }

    @Test
    @DisplayName("Cancelled beneficiary ('C') is rejected")
    void cancelledIsRejected() {
        assertThatThrownBy(() -> svc.validateActive("C"))
                .isInstanceOf(IllegalStateException.class);
    }
}
