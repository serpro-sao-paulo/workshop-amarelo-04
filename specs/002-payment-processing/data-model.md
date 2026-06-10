# Phase 1 — Data Model: Payment Processing

**Feature**: 002-payment-processing · **Date**: 2026-06-10 · Aplica ADR-001 (mapeamento Adabas→JPA).

## Entidades

### Payment (`payment`)

Origem: DDM PAGAMENTO (FNR 152). Registro de pagamento de um beneficiário numa competência.

| Campo             | Tipo          | Regras                           | Fonte                  |
| ----------------- | ------------- | -------------------------------- | ---------------------- |
| `id`              | UUID (PK)     | gerado                           | —                      |
| `cpf`             | char(11)      | NOT NULL; índice                 | PAGAMENTO.CPF-BENEF    |
| `programCode`     | varchar(4)    | NOT NULL                         | PAGAMENTO.COD-PROGRAMA |
| `competence`      | int (AAAAMM)  | NOT NULL; mês 1–12 (FR válida)   | PAGAMENTO.COMPETENCIA  |
| `grossAmount`     | numeric(11,2) | ≥ 0; truncado                    | PAGAMENTO.VLR-BRUTO    |
| `deductionAmount` | numeric(11,2) | ≥ 0                              | PAGAMENTO.VLR-DESCONTO |
| `netAmount`       | numeric(11,2) | ≥ 0 (FR-009)                     | PAGAMENTO.VLR-LIQUIDO  |
| `paymentType`     | char(1)       | `N`=normal, `D`=dezembro/13º     | PAGAMENTO.TIPO-PGTO    |
| `bonusAmount`     | numeric(11,2) | ≥ 0 (abono natalino)             | PAGAMENTO.VLR-ABONO    |
| `status`          | enum          | máquina de estados (REQ-PAY-014) | PAGAMENTO.STATUS-PGTO  |
| `generationDate`  | date          | NOT NULL                         | PAGAMENTO.DT-GERACAO   |

**Constraint de unicidade**: `(cpf, competence)` único → impõe idempotência (FR-011).

### PaymentDeduction (`payment_deduction`)

Origem: grupo PE de descontos. Tabela filha `@OneToMany` de Payment (ADR-001).

| Campo             | Tipo                 | Regras                  |
| ----------------- | -------------------- | ----------------------- |
| `id`              | UUID (PK)            | —                       |
| `payment_id`      | UUID (FK → payment)  | NOT NULL                |
| `type`            | enum `DeductionType` | `J`,`P`,`I`,`S`,`A`,`C` |
| `requestedAmount` | numeric(11,2)        | ≥ 0 (valor solicitado)  |
| `appliedAmount`   | numeric(11,2)        | ≥ 0 (após teto)         |

### PaymentCorrection (`payment_correction`)

Origem: campos VLR-CORRECAO/DT-CORRECAO. Histórico de correção retroativa.

| Campo             | Tipo                | Regras                                  |
| ----------------- | ------------------- | --------------------------------------- |
| `id`              | UUID (PK)           | —                                       |
| `payment_id`      | UUID (FK → payment) | NOT NULL                                |
| `correctedAmount` | numeric(11,2)       | > original (diferença positiva, FR-012) |
| `indexApplied`    | numeric(7,6)        | acumulado IPCA                          |
| `correctionDate`  | date                | NOT NULL                                |
| `corrected`       | boolean             | flag idempotência (`IND-CORRIGIDO='S'`) |

### MonetaryIndex (`monetary_index`)

Substitui a tabela IPCA hardcoded legada (MYS-003 / clarificação Q2).

| Campo        | Tipo             | Regras               |
| ------------ | ---------------- | -------------------- |
| `competence` | int (AAAAMM, PK) | único                |
| `ipcaRate`   | numeric(7,6)     | índice mensal        |
| `loadedAt`   | timestamp        | carga administrativa |

> Competência sem linha aqui → correção **falha explicitamente** (FR-013), nunca aplica zero silencioso.

### PayrollRun (`payroll_run`) — controle de concorrência (FR-015)

| Campo                      | Tipo      | Regras                           |
| -------------------------- | --------- | -------------------------------- |
| `competence`               | int (PK)  | único                            |
| `status`                   | enum      | `RUNNING`, `COMPLETED`, `FAILED` |
| `startedAt` / `finishedAt` | timestamp | —                                |

> Enquanto `status = RUNNING`, cálculos avulsos para a competência são rejeitados (409). Lock via `pg_advisory_xact_lock(competence)`.

## Enums / Value Objects

- **`DeductionType`** (enum): `JUDICIAL('J')`, `PENSAO('P')`, `IMPOSTO('I')`, `SINDICAL('S')`, `ADMINISTRATIVO('A')`, `CONTRIBUICAO('C')`. Mapeia letras do legado (resolve mismatch MYS-012).
- **`PaymentStatus`** (enum): `GENERATED` (inicial), `CONFIRMED`, `REJECTED` (transições controladas, REQ-PAY-014/REQ-REC-001).
- **`Money`** (VO): `BigDecimal` escala 2, `RoundingMode.DOWN`.

## Regras de cálculo (referência para os serviços)

- **Bruto** = `base × fatorReg × fatorFam × fatorRenda × fatorIdade × (1+reajuste)`, truncado (FR-001).
- **Fator renda** por faixa (FR-002): ≤300=1,0; ≤600=0,85; ≤1000=0,70; ≤1500=0,55; >1500=0,40.
- **Contribuição** (FR-006): ≤500=3%; ≤1000=5%; ≤2000=7%; >2000=9%.
- **Teto desconto** (FR-004): total não judicial ≤ 30% do bruto (trunca); judicial sem teto.
- **13º** (FR-007): `base × fatorReg × fatorIdade` em dezembro; tipo `D`.
- **Abono** (FR-008): +15% se programa `A` e dezembro.
- **Líquido** (FR-009): `max(0, bruto − descontos)`.

## Relacionamentos

```text
Payment 1 ──< PaymentDeduction
Payment 1 ──< PaymentCorrection
Payment >── (lê) SocialProgram   [contexto Beneficiário, via BeneficiaryQuery]
MonetaryIndex   (consultado por CorrectionService)
PayrollRun      (controle de lock por competência)
```
