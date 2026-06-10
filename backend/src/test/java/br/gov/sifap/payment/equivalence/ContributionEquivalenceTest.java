package br.gov.sifap.payment.equivalence;

import br.gov.sifap.payment.service.DeductionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Equivalence tests for the progressive social contribution calculation.
 * TDD: written BEFORE implementing DeductionService.calculateContribution().
 *
 * Aliquotas confirmadas pelo gestor (MYS-004 resolved):
 *   <=500 = 3%, <=1000 = 5%, <=2000 = 7%, >2000 = 9%
 *
 * source_legacy: CALCDSCT.NSN#L58-L65 (tabela CONTRIB)
 * FR-006 / REQ-PAY-006.
 * T023.
 */
@DisplayName("DeductionService — Social Contribution Equivalence (CALCDSCT.NSN#L58)")
class ContributionEquivalenceTest {

    private final DeductionService svc = new DeductionService(null, null);

    @ParameterizedTest(name = "gross={0} → contribution={1}")
    @CsvSource({
        "400.00, 12.00",    // 400 * 0.03 = 12.00
        "500.00, 15.00",    // exactly 500 * 0.03 = 15.00
        "500.01, 25.00",    // 500.01 * 0.05 = 25.0005 → truncated 25.00
        "800.00, 40.00",    // 800 * 0.05 = 40.00
        "1000.00, 50.00",   // exactly 1000 * 0.05 = 50.00
        "1500.00, 105.00",  // 1500 * 0.07 = 105.00
        "2000.00, 140.00",  // exactly 2000 * 0.07 = 140.00
        "3000.00, 270.00"   // 3000 * 0.09 = 270.00
    })
    @DisplayName("Social contribution follows progressive bracket (MYS-004: 3/5/7/9%)")
    void contributionByBracket(BigDecimal gross, BigDecimal expectedContrib) {
        // source_legacy: CALCDSCT.NSN#L58-L65
        var contrib = svc.calculateContribution(gross);
        assertThat(contrib).isEqualByComparingTo(expectedContrib);
    }
}
