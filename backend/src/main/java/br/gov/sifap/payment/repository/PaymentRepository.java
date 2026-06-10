package br.gov.sifap.payment.repository;

import br.gov.sifap.payment.domain.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for Payment entities.
 * source_legacy: PAGAMENTO.ddm · T012
 */
public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    /** Find an existing payment for the given CPF and competence (idempotency check, FR-011). */
    Optional<Payment> findByCpfAndCompetence(String cpf, int competence);

    /** Retrieve payment history for a beneficiary, ordered most recent first. */
    List<Payment> findByCpfOrderByCompetenceDesc(String cpf);

    /** Count payments for a competence — used in payroll monitoring. */
    long countByCompetence(int competence);

    /** Find all payments in a competence not yet corrected, for retroactive correction. */
    @Query("""
            SELECT p FROM Payment p
            WHERE p.cpf = :cpf
              AND p.competence >= :periodStart
              AND p.competence <= :periodEnd
              AND NOT EXISTS (
                  SELECT 1 FROM PaymentCorrection pc WHERE pc.payment = p AND pc.corrected = true
              )
            """)
    List<Payment> findUncorrectedInPeriod(@Param("cpf") String cpf,
                                          @Param("periodStart") int periodStart,
                                          @Param("periodEnd") int periodEnd);
}
