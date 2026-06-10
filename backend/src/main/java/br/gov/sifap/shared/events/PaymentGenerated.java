package br.gov.sifap.shared.events;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Domain event published when a payment is generated (calculation or payroll run).
 * Consumed by the Audit context (ADR-003).
 *
 * source_legacy: BATCHPGT.NSN#L330 (status GENERATED mapped here)
 */
public record PaymentGenerated(
        UUID paymentId,
        String cpf,
        int competence,
        BigDecimal grossAmount,
        BigDecimal netAmount,
        String paymentType
) {}
