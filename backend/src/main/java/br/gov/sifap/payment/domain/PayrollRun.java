package br.gov.sifap.payment.domain;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * Concurrency lock for the monthly payroll run per competence.
 * While status = RUNNING, single-payment calculations for the same competence
 * are rejected with 409 Conflict (FR-015, Clarification Q3).
 *
 * source_legacy: [GREENFIELD] — concurrency concern identified in Estágio 1 dependency map.
 */
@Entity
@Table(name = "payroll_run")
public class PayrollRun {

    @Id
    @Column(nullable = false)
    private int competence;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    public enum Status { RUNNING, COMPLETED, FAILED }

    protected PayrollRun() {}

    public static PayrollRun start(int competence) {
        var r = new PayrollRun();
        r.competence = competence;
        r.status = Status.RUNNING;
        r.startedAt = Instant.now();
        return r;
    }

    public void complete() { this.status = Status.COMPLETED; this.finishedAt = Instant.now(); }
    public void fail()     { this.status = Status.FAILED;    this.finishedAt = Instant.now(); }

    public int getCompetence() { return competence; }
    public Status getStatus() { return status; }
    public boolean isRunning() { return status == Status.RUNNING; }
}
