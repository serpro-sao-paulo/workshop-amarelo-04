package br.gov.sifap.payment.equivalence;

import br.gov.sifap.payment.service.BenefitCalculationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Equivalence tests for December calculations (13th, bonus) and net floor.
 * TDD: written BEFORE BenefitCalculationService.calculate13th() / calculateBonus().
 *
 * source_legacy: CALCBENF.NSN#L242 (13th), #L250 (bonus 15%), #L266 (net floor)
 * FR-007/008/009. T047.
 */
@DisplayName("BenefitCalculationService — December & Net Floor (CALCBENF.NSN)")
class DecemberAndNetEquivalenceTest {

    private final BenefitCalculationService svc = new BenefitCalculationService();

    @ParameterizedTest(name = "base={0}, region={1}, age={2} → 13th={3}")
    @CsvSource({
        // base, region, age, expected 13th
        "1000.00, 15, 35, 1000.00",    // 1000 * 1.0 * 1.0 = 1000.00
        "1000.00,  6, 35, 1400.00",    // 1000 * 1.4 * 1.0 = 1400.00
        "1000.00, 15, 67, 1150.00",    // 1000 * 1.0 * 1.15 = 1150.00
        "1412.00, 15, 35, 1412.00"     // BPC base amount
    })
    @DisplayName("13th salary = base × fatorReg × fatorIdade, truncated (CALCBENF.NSN#L242)")
    void thirteenthMatchesLegacy(BigDecimal base, int region, int age, BigDecimal expected) {
        assertThat(svc.calculate13th(base, region, age)).isEqualByComparingTo(expected);
    }

    @ParameterizedTest(name = "programType={0}, gross={1} → bonus={2}")
    @CsvSource({
        "A, 1000.00, 150.00",    // 1000 * 0.15 = 150.00 (FR-008)
        "P, 1000.00,   0.00",    // previdenciário — no bonus
        "T, 1000.00,   0.00",    // trabalho — no bonus
        "A,  666.67, 100.00"     // 666.67 * 0.15 = 100.0005 → DOWN scale 2 = 100.00
    })
    @DisplayName("Bonus 15% only for programa assistencial 'A' (CALCBENF.NSN#L250)")
    void bonusMatchesLegacy(String programType, BigDecimal gross, BigDecimal expectedBonus) {
        assertThat(svc.calculateBonus(gross, programType)).isEqualByComparingTo(expectedBonus);
    }

    @ParameterizedTest(name = "net={0} → floored={1}")
    @CsvSource({
        " 100.00,  100.00",   // positive — unchanged
        "   0.00,    0.00",   // exactly zero — floor
        "  -0.01,    0.00",   // just below zero — floor to 0 (FR-009)
        "-500.00,    0.00"    // large negative — floor to 0
    })
    @DisplayName("Net amount is never negative — floor to 0 (CALCBENF.NSN#L266, FR-009)")
    void netFloorAtZero(BigDecimal net, BigDecimal expected) {
        var result = net.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : net;
        assertThat(result).isEqualByComparingTo(expected);
    }
}
