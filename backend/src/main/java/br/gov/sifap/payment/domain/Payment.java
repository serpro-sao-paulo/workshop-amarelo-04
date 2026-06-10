package br.gov.sifap.payment.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * JPA entity for a payment record.
 * Maps to DDM PAGAMENTO (FNR 152). Unique on (cpf, competence) for idempotency (FR-011).
 *
 * source_legacy: PAGAMENTO.ddm · BATCHPGT.NSN#L330 (status GENERATED)
 * ADR-001: deductions are a child table (@OneToMany).
 */
@Entity
@Table(name = "payment",
       uniqueConstraints = @UniqueConstraint(name = "uq_payment_cpf_competence",
               columnNames = {"cpf", "competence"}))
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 11)
    private String cpf;

    @Column(name = "program_code", nullable = false, length = 4)
    private String programCode;

    /** Competence in AAAAMM format. */
    @Column(nullable = false)
    private int competence;

    /** Gross amount — BigDecimal scale=2 truncated (Constitution Principle III). */
    @Column(name = "gross_amount", nullable = false, precision = 11, scale = 2)
    private BigDecimal grossAmount;

    @Column(name = "deduction_amount", nullable = false, precision = 11, scale = 2)
    private BigDecimal deductionAmount;

    /** Net amount — always ≥ 0 (FR-009). */
    @Column(name = "net_amount", nullable = false, precision = 11, scale = 2)
    private BigDecimal netAmount;

    /** N=normal, D=13th-salary December. */
    @Column(name = "payment_type", nullable = false, length = 1)
    private String paymentType;

    /** Christmas bonus (programa assistencial 'A' in December). */
    @Column(name = "bonus_amount", nullable = false, precision = 11, scale = 2)
    private BigDecimal bonusAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;

    @Column(name = "generation_date", nullable = false)
    private LocalDate generationDate;

    @OneToMany(mappedBy = "payment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PaymentDeduction> deductions = new ArrayList<>();

    @OneToMany(mappedBy = "payment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PaymentCorrection> corrections = new ArrayList<>();

    protected Payment() {}

    public static Payment create(String cpf, String programCode, int competence,
                                  BigDecimal grossAmount, BigDecimal deductionAmount,
                                  BigDecimal netAmount, String paymentType,
                                  BigDecimal bonusAmount) {
        var p = new Payment();
        p.cpf = cpf;
        p.programCode = programCode;
        p.competence = competence;
        p.grossAmount = grossAmount;
        p.deductionAmount = deductionAmount;
        p.netAmount = netAmount;
        p.paymentType = paymentType;
        p.bonusAmount = bonusAmount;
        p.status = PaymentStatus.GENERATED;
        p.generationDate = LocalDate.now();
        return p;
    }

    public void transitionTo(PaymentStatus next) {
        this.status.validateTransitionTo(next);
        this.status = next;
    }

    public void addDeduction(PaymentDeduction d) {
        d.setPayment(this);
        this.deductions.add(d);
    }

    public void addCorrection(PaymentCorrection c) {
        c.setPayment(this);
        this.corrections.add(c);
    }

    // --- getters ---
    public UUID getId() { return id; }
    public String getCpf() { return cpf; }
    public String getProgramCode() { return programCode; }
    public int getCompetence() { return competence; }
    public BigDecimal getGrossAmount() { return grossAmount; }
    public BigDecimal getDeductionAmount() { return deductionAmount; }
    public BigDecimal getNetAmount() { return netAmount; }
    public String getPaymentType() { return paymentType; }
    public BigDecimal getBonusAmount() { return bonusAmount; }
    public PaymentStatus getStatus() { return status; }
    public LocalDate getGenerationDate() { return generationDate; }
    public List<PaymentDeduction> getDeductions() { return deductions; }
    public List<PaymentCorrection> getCorrections() { return corrections; }
}
