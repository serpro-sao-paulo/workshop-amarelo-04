package br.gov.sifap.payment.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Record of a retroactive IPCA correction applied to a payment.
 *
 * source_legacy: CALCCORR.NSN#L128 · FR-012/013
 */
@Entity
@Table(name = "payment_correction")
public class PaymentCorrection {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_id", nullable = false)
    private Payment payment;

    @Column(name = "corrected_amount", nullable = false, precision = 11, scale = 2)
    private BigDecimal correctedAmount;

    @Column(name = "index_applied", nullable = false, precision = 7, scale = 6)
    private BigDecimal indexApplied;

    @Column(name = "correction_date", nullable = false)
    private LocalDate correctionDate;

    /** Idempotency flag — once set to true, the payment won't be corrected again (FR-012). */
    @Column(nullable = false)
    private boolean corrected;

    protected PaymentCorrection() {}

    public static PaymentCorrection of(BigDecimal correctedAmount, BigDecimal indexApplied) {
        var c = new PaymentCorrection();
        c.correctedAmount = correctedAmount;
        c.indexApplied = indexApplied;
        c.correctionDate = LocalDate.now();
        c.corrected = true;
        return c;
    }

    void setPayment(Payment payment) { this.payment = payment; }

    public UUID getId() { return id; }
    public BigDecimal getCorrectedAmount() { return correctedAmount; }
    public BigDecimal getIndexApplied() { return indexApplied; }
    public boolean isCorrected() { return corrected; }
}
