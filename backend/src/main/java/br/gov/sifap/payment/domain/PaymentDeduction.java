package br.gov.sifap.payment.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * A single deduction line applied to a payment.
 * Child table of Payment (ADR-001: PE group → @OneToMany).
 *
 * source_legacy: CALCDSCT.NSN#L122-L162
 */
@Entity
@Table(name = "payment_deduction")
public class PaymentDeduction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_id", nullable = false)
    private Payment payment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DeductionType type;

    /** Amount originally requested before cap. */
    @Column(name = "requested_amount", nullable = false, precision = 11, scale = 2)
    private BigDecimal requestedAmount;

    /** Amount actually applied (after 30% cap for non-judicial). */
    @Column(name = "applied_amount", nullable = false, precision = 11, scale = 2)
    private BigDecimal appliedAmount;

    protected PaymentDeduction() {}

    public static PaymentDeduction of(DeductionType type,
                                      BigDecimal requestedAmount,
                                      BigDecimal appliedAmount) {
        var d = new PaymentDeduction();
        d.type = type;
        d.requestedAmount = requestedAmount;
        d.appliedAmount = appliedAmount;
        return d;
    }

    void setPayment(Payment payment) { this.payment = payment; }

    public UUID getId() { return id; }
    public DeductionType getType() { return type; }
    public BigDecimal getRequestedAmount() { return requestedAmount; }
    public BigDecimal getAppliedAmount() { return appliedAmount; }
}
