package br.gov.sifap.payment.domain;

/**
 * State machine for the payment lifecycle.
 *
 * Initial state: GENERATED (created by calculation or payroll run — BATCHPGT.NSN#L330).
 * Transitions managed by the service layer; invalid transitions are rejected.
 *
 * Source: data-model.md §PaymentStatus · FR-014 / REQ-PAY-014.
 * source_legacy: BATCHPGT.NSN#L330
 */
public enum PaymentStatus {

    /** Payment calculated and stored; awaiting bank dispatch (initial state). */
    GENERATED,

    /** Bank confirmed the credit to the beneficiary (after reconciliation). */
    CONFIRMED,

    /** Payment rejected by the bank or cancelled before processing. */
    REJECTED;

    /**
     * Validates that the transition from this status to {@code next} is allowed.
     *
     * @throws IllegalStateException if the transition is invalid.
     */
    public void validateTransitionTo(PaymentStatus next) {
        boolean valid = switch (this) {
            case GENERATED -> next == CONFIRMED || next == REJECTED;
            case CONFIRMED, REJECTED -> false; // terminal states
        };
        if (!valid) {
            throw new IllegalStateException(
                    "Invalid payment status transition: %s → %s".formatted(this, next));
        }
    }
}
