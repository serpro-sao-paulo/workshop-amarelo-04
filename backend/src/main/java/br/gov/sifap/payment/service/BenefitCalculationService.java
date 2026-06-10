package br.gov.sifap.payment.service;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Core benefit calculation logic — single source of truth for both
 * single-payment calculation and the monthly payroll run (ADR-002, FR-010).
 *
 * Formula (MYS-001 resolved — multiplicative, not additive):
 *   gross = base × fatorReg × fatorFam × fatorRenda × fatorIdade × (1 + reajuste)
 *   all amounts TRUNCATED to 2 decimal places (Constitution Principle III)
 *
 * source_legacy: CALCBENF.NSN#L225 (formula), #L120 (income factor), #L204 (age factor),
 *                #L186 (family factor), #L91 (regional table)
 */
@Component
public class BenefitCalculationService {

    private static final BigDecimal[] REGIONAL_FACTORS = {
        // index 0 unused; 1=AC, 2=AM, 3=AP, 4=PA, 5=RO, 6=MA, 7=PI, 8=CE, 9=BA, 10=PE
        // 11=SP, 12=RJ, 13=MG, 14=ES, 15=REF, 16=PR, 17=SC, 18=RS, 19=MS, 20=MT
        // 21=GO, 22=TO, 23=DF, 24=RR, 25=SE, 26=RESERVA, 27=RESERVA
        BigDecimal.ONE,             // 0 unused
        bd("1.3500"), // 1  AC  (source: CALCBENF.NSN#L93)
        bd("1.3200"), // 2  AM
        bd("1.3000"), // 3  AP
        bd("1.2800"), // 4  PA
        bd("1.3100"), // 5  RO
        bd("1.4000"), // 6  MA
        bd("1.3800"), // 7  PI
        bd("1.3500"), // 8  CE
        bd("1.3200"), // 9  BA
        bd("1.3600"), // 10 PE
        bd("1.1000"), // 11 SP
        bd("1.1200"), // 12 RJ
        bd("1.0800"), // 13 MG
        bd("1.0500"), // 14 ES
        bd("1.0000"), // 15 REF
        bd("1.0500"), // 16 PR
        bd("1.0700"), // 17 SC
        bd("1.0300"), // 18 RS
        bd("1.1500"), // 19 MS
        bd("1.2000"), // 20 MT
        bd("1.1800"), // 21 GO
        bd("1.2500"), // 22 TO
        bd("1.1000"), // 23 DF
        bd("1.2200"), // 24 RR
        bd("1.3300"), // 25 SE
        bd("1.0000"), // 26 RESERVA
        bd("1.0000")  // 27 RESERVA
    };

    /**
     * Validates that the beneficiary status is active ('A').
     * source_legacy: CALCBENF.NSN#L160
     */
    public void validateActive(String status) {
        if (!"A".equals(status)) {
            throw new IllegalStateException(
                    "Beneficiary is not active — status: %s (CALCBENF.NSN#L160)".formatted(status));
        }
    }

    /**
     * Calculates the gross benefit amount using the multiplicative formula.
     * source_legacy: CALCBENF.NSN#L225 (formula), FR-001.
     */
    public BigDecimal calculateGross(BigDecimal base, BigDecimal adjustmentFactor,
                                      int regionCode, int dependents,
                                      BigDecimal familyIncome, int age) {
        var fatorReg    = regionalFactor(regionCode);
        var fatorFam    = familyFactor(dependents);
        var fatorRenda  = incomeFactorFor(familyIncome);
        var fatorIdade  = ageFactor(age);
        var reajuste    = BigDecimal.ONE.add(adjustmentFactor);

        var gross = base
                .multiply(fatorReg)
                .multiply(fatorFam)
                .multiply(fatorRenda)
                .multiply(fatorIdade)
                .multiply(reajuste);

        return truncate(gross);
    }

    /**
     * Income factor by bracket.
     * source_legacy: CALCBENF.NSN#L120 (table), FR-002 / REQ-PAY-002.
     */
    public BigDecimal incomeFactorFor(BigDecimal income) {
        if (income.compareTo(bd("300.00")) <= 0) return bd("1.0000");
        if (income.compareTo(bd("600.00")) <= 0) return bd("0.8500");
        if (income.compareTo(bd("1000.00")) <= 0) return bd("0.7000");
        if (income.compareTo(bd("1500.00")) <= 0) return bd("0.5500");
        return bd("0.4000");
    }

    /**
     * Age factor.
     * source_legacy: CALCBENF.NSN#L204-L219.
     */
    public BigDecimal ageFactor(int age) {
        if (age >= 65) return bd("1.1500");
        if (age >= 60) return bd("1.1000");
        if (age < 18)  return bd("1.0500");  // MYS-010: confirmed as intentional
        return BigDecimal.ONE;
    }

    /**
     * Family (dependent) factor.
     * source_legacy: CALCBENF.NSN#L186-L199 (max >4 accepted, MYS-006 resolved: limit=5).
     */
    public BigDecimal familyFactor(int dependents) {
        if (dependents == 0) return BigDecimal.ONE;
        if (dependents <= 2) return bd("1.0000").add(bd("0.0500").multiply(bd(String.valueOf(dependents))));
        if (dependents <= 4) return bd("1.1000").add(bd("0.0300").multiply(bd(String.valueOf(dependents - 2))));
        return bd("1.1600").add(bd("0.0200").multiply(bd(String.valueOf(dependents - 4))));
    }

    // --- December (13th / bonus) calculations ---

    /**
     * 13th salary amount: base × fatorReg × fatorIdade.
     * source_legacy: CALCBENF.NSN#L242, FR-007.
     */
    public BigDecimal calculate13th(BigDecimal base, int regionCode, int age) {
        return truncate(base.multiply(regionalFactor(regionCode)).multiply(ageFactor(age)));
    }

    /**
     * Christmas bonus: 15% of benefit, only for programa assistencial ('A') in December.
     * source_legacy: CALCBENF.NSN#L250, FR-008.
     */
    public BigDecimal calculateBonus(BigDecimal grossBenefit, String programType) {
        if ("A".equals(programType)) {
            return truncate(grossBenefit.multiply(bd("0.15")));
        }
        return BigDecimal.ZERO;
    }

    /** Whether the competence is December (month=12). */
    public boolean isDecember(int competence) {
        return competence % 100 == 12;
    }

    // --- helpers ---

    private BigDecimal regionalFactor(int regionCode) {
        if (regionCode >= 1 && regionCode <= 27) return REGIONAL_FACTORS[regionCode];
        return BigDecimal.ONE; // outside table → 1.0000 (MYS-005: region 99 removed)
    }

    /** Truncate to 2 decimal places — Constitution Principle III. */
    public BigDecimal truncate(BigDecimal value) {
        return value.setScale(2, RoundingMode.DOWN);
    }

    private static BigDecimal bd(String v) { return new BigDecimal(v); }
}
