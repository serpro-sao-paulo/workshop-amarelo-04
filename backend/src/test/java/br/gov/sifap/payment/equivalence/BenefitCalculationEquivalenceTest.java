package br.gov.sifap.payment.equivalence;

import br.gov.sifap.payment.service.BenefitCalculationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Equivalence tests for benefit calculation — validates parity with the legacy CALCBENF.NSN.
 * These tests are written FIRST (TDD red) before implementing BenefitCalculationService.
 *
 * source_legacy: CALCBENF.NSN#L225 (formula), CALCBENF.NSN#L120 (income factor)
 * Constitution Principle II (TDD), Principle III (truncation).
 * T016.
 */
@DisplayName("BenefitCalculation — Legacy Equivalence (CALCBENF.NSN)")
class BenefitCalculationEquivalenceTest {

    private final BenefitCalculationService svc = new BenefitCalculationService();

    // Formula: base * fatorReg * fatorFam * fatorRenda * fatorIdade * (1 + reajuste), DOWN truncated
    @ParameterizedTest(name = "{0}: base={1}, adj={2}, region={3}, deps={4}, income={5}, age={6} → {7}")
    @CsvSource({
        // desc, base, adjustment, region, deps, income, age, expectedGross
        "base_reference,       1000.00, 0.0000, 15, 0,  200.00, 35, 1000.00",
        "nordeste_region,      1000.00, 0.0000,  6, 0,  200.00, 35, 1400.00",
        "sp_2dep_income500,    1000.00, 0.0000, 11, 2,  500.00, 35, 1028.50",
        "elderly_65plus,       1000.00, 0.0000, 15, 0,  200.00, 67, 1150.00",
        "high_income,          1000.00, 0.0000, 15, 0, 2000.00, 35,  400.00",
        "with_reajuste,        1000.00, 0.0500, 15, 0,  200.00, 35, 1050.00",
        // Truncation: 333.34 * all-1s = 333.34 (exact — confirm truncation not rounding)
        "truncation_exact,      333.34, 0.0000, 15, 0,  200.00, 35,  333.34"
    })
    @DisplayName("Gross amount matches legacy CALCBENF.NSN formula (truncated)")
    void grossAmountMatchesLegacy(String desc,
                                   BigDecimal base, BigDecimal adjustment,
                                   int region, int deps, BigDecimal income,
                                   int age, BigDecimal expectedGross) {
        // source_legacy: CALCBENF.NSN#L225 — formula confirmed as multiplicative (MYS-001 resolved)
        var gross = svc.calculateGross(base, adjustment, region, deps, income, age);
        assertThat(gross).as(desc + ": gross")
                .isEqualByComparingTo(expectedGross);
    }

    @ParameterizedTest(name = "income={0} → factor={1}")
    @CsvSource({
        "200.00, 1.0000",   // <=300
        "300.00, 1.0000",   // exactly 300 — boundary
        "500.00, 0.8500",   // <=600
        "600.00, 0.8500",   // exactly 600 — boundary
        "800.00, 0.7000",   // <=1000
        "1200.00, 0.5500",  // <=1500
        "2000.00, 0.4000"   // >1500
    })
    @DisplayName("Income factor by bracket (CALCBENF.NSN#L120, FR-002, REQ-PAY-002)")
    void incomeFactorByBracket(BigDecimal income, BigDecimal expectedFactor) {
        // source_legacy: CALCBENF.NSN#L120
        assertThat(svc.incomeFactorFor(income)).isEqualByComparingTo(expectedFactor);
    }
}
