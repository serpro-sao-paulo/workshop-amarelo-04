package br.gov.sifap.payment.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Monthly IPCA index stored in the database (replaces the legacy hardcoded table).
 * Populated by administrative data loading.
 * If no row exists for a competence, correction MUST fail explicitly (FR-013).
 *
 * source_legacy: CALCCORR.NSN#L55-L95 (hardcoded table — replaced by this entity, MYS-003)
 * Clarification Q2: table in own database, no external API dependency at runtime.
 */
@Entity
@Table(name = "monetary_index")
public class MonetaryIndex {

    /** Competence in AAAAMM format — primary key. */
    @Id
    @Column(nullable = false)
    private int competence;

    /** Monthly IPCA rate (e.g., 0.004500 = 0.45%). */
    @Column(name = "ipca_rate", nullable = false, precision = 7, scale = 6)
    private BigDecimal ipcaRate;

    @Column(name = "loaded_at", nullable = false)
    private Instant loadedAt;

    protected MonetaryIndex() {}

    public int getCompetence() { return competence; }
    public BigDecimal getIpcaRate() { return ipcaRate; }
}
