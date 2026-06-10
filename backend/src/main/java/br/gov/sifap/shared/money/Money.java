package br.gov.sifap.shared.money;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Value Object for monetary amounts.
 * ALWAYS uses scale=2 and RoundingMode.DOWN (truncation, not rounding),
 * ensuring parity with the legacy SIFAP behaviour.
 *
 * Source: data-model.md §Enums/VOs · Constitution Principle III.
 */
public record Money(BigDecimal amount) {

    public static final Money ZERO = new Money(BigDecimal.ZERO);

    public Money {
        if (amount == null) throw new IllegalArgumentException("amount must not be null");
        amount = amount.setScale(2, RoundingMode.DOWN);
    }

    public static Money of(BigDecimal value) {
        return new Money(value);
    }

    public static Money of(String value) {
        return new Money(new BigDecimal(value));
    }

    public Money add(Money other) {
        return new Money(this.amount.add(other.amount));
    }

    public Money subtract(Money other) {
        return new Money(this.amount.subtract(other.amount));
    }

    public Money multiply(BigDecimal factor) {
        return new Money(this.amount.multiply(factor));
    }

    public Money multiply(String factor) {
        return multiply(new BigDecimal(factor));
    }

    /** Returns max(this, ZERO) — implements the net-amount floor (FR-009). */
    public Money floorZero() {
        return this.amount.compareTo(BigDecimal.ZERO) < 0 ? ZERO : this;
    }

    public boolean isGreaterThan(Money other) {
        return this.amount.compareTo(other.amount) > 0;
    }

    public boolean isLessThanOrEqual(BigDecimal threshold) {
        return this.amount.compareTo(threshold) <= 0;
    }

    @Override
    public String toString() {
        return amount.toPlainString();
    }
}
