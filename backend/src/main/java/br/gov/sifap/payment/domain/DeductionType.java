package br.gov.sifap.payment.domain;

/**
 * Types of deductions applied to a payment.
 * Maps the single-letter codes used in the legacy CALCDSCT.NSN.
 *
 * Source: data-model.md §DeductionType · MYS-012 (mismatch with doc codes 01-05 resolved here).
 * source_legacy: CALCDSCT.NSN#L122-L162
 */
public enum DeductionType {

    /** Ordens judiciais de penhora ou bloqueio — no cap (FR-004). */
    JUDICIAL('J'),

    /** Pensão alimentícia. */
    PENSAO('P'),

    /** Imposto de Renda retido na fonte. */
    IMPOSTO('I'),

    /** Desconto sindical — fixed at 1% of gross (DSCT-4). */
    SINDICAL('S'),

    /** Desconto administrativo (consignação voluntária). */
    ADMINISTRATIVO('A'),

    /** Contribuição social obrigatória — calculated separately before the cap (FR-006). */
    CONTRIBUICAO('C');

    private final char legacyCode;

    DeductionType(char legacyCode) {
        this.legacyCode = legacyCode;
    }

    public char getLegacyCode() {
        return legacyCode;
    }

    public static DeductionType fromCode(char code) {
        for (DeductionType t : values()) {
            if (t.legacyCode == code) return t;
        }
        throw new IllegalArgumentException("Unknown deduction code: " + code);
    }

    /** Judicial deductions bypass the 30% cap — FR-004. */
    public boolean isCapped() {
        return this != JUDICIAL;
    }
}
