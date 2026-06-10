-- Flyway migration V1: Payment Processing schema
-- Feature: 002-payment-processing · date: 2026-06-10
-- source_legacy: PAGAMENTO.ddm (FNR 152), CALCDSCT.NSN, BATCHPGT.NSN

CREATE TABLE payment (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    cpf              VARCHAR(11)  NOT NULL,
    program_code     VARCHAR(4)   NOT NULL,
    competence       INT          NOT NULL,
    gross_amount     NUMERIC(11,2) NOT NULL CHECK (gross_amount >= 0),
    deduction_amount NUMERIC(11,2) NOT NULL CHECK (deduction_amount >= 0),
    net_amount       NUMERIC(11,2) NOT NULL CHECK (net_amount >= 0),
    payment_type     VARCHAR(1)      NOT NULL CHECK (payment_type IN ('N','D')),
    bonus_amount     NUMERIC(11,2) NOT NULL CHECK (bonus_amount >= 0),
    status           VARCHAR(20)  NOT NULL CHECK (status IN ('GENERATED','CONFIRMED','REJECTED')),
    generation_date  DATE         NOT NULL,

    CONSTRAINT uq_payment_cpf_competence UNIQUE (cpf, competence)
);

CREATE INDEX idx_payment_cpf ON payment (cpf);
CREATE INDEX idx_payment_competence ON payment (competence);
CREATE INDEX idx_payment_status ON payment (status);

CREATE TABLE payment_deduction (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_id       UUID         NOT NULL REFERENCES payment(id) ON DELETE CASCADE,
    type             VARCHAR(20)  NOT NULL,
    requested_amount NUMERIC(11,2) NOT NULL CHECK (requested_amount >= 0),
    applied_amount   NUMERIC(11,2) NOT NULL CHECK (applied_amount >= 0)
);

CREATE INDEX idx_deduction_payment ON payment_deduction (payment_id);

CREATE TABLE payment_correction (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_id       UUID         NOT NULL REFERENCES payment(id) ON DELETE CASCADE,
    corrected_amount NUMERIC(11,2) NOT NULL CHECK (corrected_amount >= 0),
    index_applied    NUMERIC(7,6) NOT NULL,
    correction_date  DATE         NOT NULL,
    corrected        BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE INDEX idx_correction_payment ON payment_correction (payment_id);

-- MonetaryIndex: replaces the hardcoded IPCA table in CALCCORR.NSN (MYS-003)
CREATE TABLE monetary_index (
    competence  INT         PRIMARY KEY,
    ipca_rate   NUMERIC(7,6) NOT NULL,
    loaded_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- PayrollRun: concurrency lock per competence (FR-015)
CREATE TABLE payroll_run (
    competence  INT          PRIMARY KEY,
    status      VARCHAR(20)  NOT NULL CHECK (status IN ('RUNNING','COMPLETED','FAILED')),
    started_at  TIMESTAMPTZ  NOT NULL,
    finished_at TIMESTAMPTZ
);

COMMENT ON TABLE payment            IS 'DDM PAGAMENTO (FNR 152) — payment records';
COMMENT ON TABLE payment_deduction  IS 'PE group deductions — ADR-001 child table';
COMMENT ON TABLE payment_correction IS 'Retroactive IPCA correction history';
COMMENT ON TABLE monetary_index     IS 'IPCA monthly indices — replaces CALCCORR hardcoded table (MYS-003)';
COMMENT ON TABLE payroll_run        IS 'Concurrency lock for monthly payroll per competence (FR-015)';
