package br.gov.sifap.payment.events;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Domain event published when a non-judicial deduction total is trimmed to the 30% cap.
 * Consumed by the Audit context to record the conformance event (FR-005, ADR-003).
 * Moved to payment.events so Spring Modulith allows payment module to access it directly.
 *
 * source_legacy: [GREENFIELD] — conformance fix for MYS-002 (legacy CALCDSCT silently truncated).
 */
public record DeductionTrimmed(
        UUID paymentId,
        String cpf,
        BigDecimal requestedTotal,
        BigDecimal appliedTotal
) {}
