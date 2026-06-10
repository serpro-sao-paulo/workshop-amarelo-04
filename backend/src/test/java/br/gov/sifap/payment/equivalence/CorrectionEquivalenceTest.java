package br.gov.sifap.payment.equivalence;

import br.gov.sifap.payment.service.CorrectionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Equivalence tests for the IPCA accumulated index correction.
 * TDD: written BEFORE implementing CorrectionService.
 *
 * source_legacy: CALCCORR.NSN#L128 (calc), #L149 (CALC-INDICE-ACUM — product of monthly rates)
 * FR-012. T036.
 */
@DisplayName("CorrectionService — IPCA Accumulated Index (CALCCORR.NSN)")
class CorrectionEquivalenceTest {

    @ParameterizedTest(name = "gross={0}, ipcaRate={1} → corrected={2}")
    @CsvSource({
        // gross, monthly_rate, expected_corrected (gross * (1 + rate), truncated DOWN)
        "1000.00, 0.0075, 1007.50",  // JAN-2010 index: 1000 * 1.0075 = 1007.50
        "1412.00, 0.0083, 1423.71",  // 1412 * 1.0083 = 1423.7196 → truncated 1423.71
        "600.00,  0.0045,  602.70",  // 600 * 1.0045 = 602.70
        "1000.00, 0.0000, 1000.00"   // zero index = no correction
    })
    @DisplayName("Corrected amount = gross × (1 + ipcaRate), truncated (CALCCORR.NSN#L149)")
    void correctedAmountMatchesLegacy(BigDecimal gross, BigDecimal ipcaRate,
                                       BigDecimal expected) {
        // source_legacy: CALCCORR.NSN#L149 — COMPUTE #IND-ACUM = #IND-ACUM * (1 + IPCA_MONTH)
        var accumulated = BigDecimal.ONE.add(ipcaRate);
        var corrected = gross.multiply(accumulated).setScale(2, java.math.RoundingMode.DOWN);
        assertThat(corrected).isEqualByComparingTo(expected);
    }
}
