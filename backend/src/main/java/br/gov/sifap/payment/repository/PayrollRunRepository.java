package br.gov.sifap.payment.repository;

import br.gov.sifap.payment.domain.PayrollRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Repository for PayrollRun concurrency lock.
 * source_legacy: [GREENFIELD] — FR-015, T012.
 */
public interface PayrollRunRepository extends JpaRepository<PayrollRun, Integer> {
    Optional<PayrollRun> findByCompetenceAndStatus(int competence, PayrollRun.Status status);
}
