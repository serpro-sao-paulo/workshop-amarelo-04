package br.gov.sifap.payment.service;

/**
 * Thrown when a single-payment calculation is attempted while
 * the monthly payroll is running for the same competence (FR-015).
 * Maps to HTTP 409 in PaymentController.
 */
public class PayrollRunningException extends RuntimeException {
    public PayrollRunningException(String message) { super(message); }
}
