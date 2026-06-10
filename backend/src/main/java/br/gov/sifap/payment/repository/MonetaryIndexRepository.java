package br.gov.sifap.payment.repository;

import br.gov.sifap.payment.domain.MonetaryIndex;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository for the IPCA monetary index table.
 * source_legacy: CALCCORR.NSN#L55-L95 (replaces hardcoded table, MYS-003)
 * T012.
 */
public interface MonetaryIndexRepository extends JpaRepository<MonetaryIndex, Integer> {
    // findById(competence) returns Optional.empty() → CorrectionService throws (FR-013)
}
