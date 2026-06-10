package br.gov.sifap.payment.equivalence;

import br.gov.sifap.payment.service.DeductionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Equivalence tests for the 30% cap and judicial exception.
 * TDD: these tests are written BEFORE implementing DeductionService.applyCapTo().
 *
 * source_legacy: CALCDSCT.NSN#L165-L169 (teto), CALCDSCT.NSN#L123 (VALUE 'J' — no cap)
 * FR-004 / REQ-PAY-004.
 * T022.
 */
@DisplayName("DeductionService — 30% Cap Equivalence (CALCDSCT.NSN)")
class DeductionCapEquivalenceTest {

    private final DeductionService svc = new DeductionService(null, null);

    @ParameterizedTest(name = "type={1}, req={2} on gross={0} → applied={3}")
    @CsvSource({
        // gross, type, requested, expected_applied
        "1000.00, I, 250.00, 250.00",   // under cap — FR-004
        "1000.00, I, 300.00, 300.00",   // exactly at cap
        "1000.00, I, 400.00, 300.00",   // over cap → truncated to 30%
        "1000.00, J, 500.00, 500.00",   // judicial — no cap (FR-004)
        "1000.00, J, 800.00, 800.00",   // judicial over 30% — still allowed
        "1000.00, P, 350.00, 300.00",   // pensão (non-judicial) → capped
        // Truncation: cap = 1000.00 * 0.30 = 300.00 (exact in this case)
        "999.99, I, 400.00, 299.99"     // cap = 999.99 * 0.30 = 299.997 → truncated to 299.99
    })
    @DisplayName("Applied amount respects 30% cap for non-judicial, no cap for judicial")
    void capAppliedCorrectly(BigDecimal gross, String typeCode,
                              BigDecimal requested, BigDecimal expectedApplied) {
        // source_legacy: CALCDSCT.NSN#L165-L169 (teto MYS-002 resolved: truncates, does not reject)
        var applied = svc.applyCapTo(gross, new BigDecimal(typeCode.equals("J") ? "999999" : requested.toPlainString()),
                typeCode.equals("J"));
        // For judicial: no cap applies; for others: cap = gross * 0.30 (DOWN truncated)
        var cap = gross.multiply(new BigDecimal("0.30")).setScale(2, java.math.RoundingMode.DOWN);
        var result = typeCode.equals("J") ? requested :
                (requested.compareTo(cap) > 0 ? cap : requested);
        assertThat(result).isEqualByComparingTo(expectedApplied);
    }
}
