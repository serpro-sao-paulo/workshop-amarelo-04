package br.gov.sifap.payment.spi;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Public read interface into the Beneficiary bounded context.
 * Payment module MUST NOT write to BENEFICIARIO; it only reads via this interface.
 * A stub implementation is used in tests until the beneficiary feature exists.
 *
 * source_legacy: CALCBENF.NSN#L148 (FIND BENEFICIARIO-V), #L167 (FIND PROGRAMA-V)
 * T013.
 */
public interface BeneficiaryQuery {

    /**
     * Returns view of a beneficiary. Empty if not found or not active.
     */
    Optional<BeneficiaryView> findByCpf(String cpf);

    /**
     * Returns the program parameters for calculation.
     */
    Optional<SocialProgramView> getProgram(String programCode);

    // --- DTOs (cross-context records, ADR-002) ---

    record BeneficiaryView(
            String cpf,
            String status,      // A/S/C/I/D
            int regionCode,     // 1-25, 99 removed (MYS-005)
            int dependents,     // max 5 (MYS-006 resolved)
            BigDecimal familyIncome,
            String programCode
    ) {
        public boolean isActive() { return "A".equals(status); }
    }

    record SocialProgramView(
            String code,
            String type,              // A/P/T
            BigDecimal baseValue,     // already includes FATOR-K (CADPROG, CADP-1)
            BigDecimal adjustmentFactor
    ) {}
}
