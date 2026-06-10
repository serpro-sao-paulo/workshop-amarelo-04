package br.gov.sifap.payment.service;

/**
 * Thrown when no IPCA index exists for a requested competence.
 * Maps to HTTP 422 in PaymentController.
 * source_legacy: [GREENFIELD] — FR-013 / MYS-003 fix.
 */
public class MissingMonetaryIndexException extends RuntimeException {
    public MissingMonetaryIndexException(String message) { super(message); }
}
