package br.gov.sifap.payment.unit;

import br.gov.sifap.payment.service.CorrectionService;
import br.gov.sifap.payment.service.MissingMonetaryIndexException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for CorrectionService validation rules.
 * T037/T038.
 */
@DisplayName("CorrectionService — Rules (FR-012/013)")
class CorrectionRulesTest {

    @Test
    @DisplayName("periodStart > periodEnd is rejected (CALCCORR.NSN#L118)")
    void invalidPeriodRejected() {
        var svc = new CorrectionService(null, null);
        assertThatThrownBy(() -> svc.applyRetroactiveCorrection("12345678901", 202606, 202601))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("periodStart");
    }
}
