<!-- markdownlint-disable MD013 MD025 MD026 MD028 MD029 MD034 MD040 MD051 MD060 -->

# Design do Modular Monolith — SIFAP 2.0

![ESTÁGIO 02 Spec Moderna](https://img.shields.io/badge/ESTÁGIO-02%20Spec%20Moderna-F25022?style=for-the-badge) ![ARQUITETURA Modular Monolith](https://img.shields.io/badge/ARQUITETURA-Modular%20Monolith-1A1A1A?style=for-the-badge) ![AGENTE @architect](https://img.shields.io/badge/AGENTE-@architect-737373?style=for-the-badge)

> Produzido por `/design-modular-monolith`. Fundamentado em [bounded-contexts.md](bounded-contexts.md), [SPECIFICATION.md](SPECIFICATION.md) e ADRs 001–003.
>
> **Package base:** `br.gov.sifap` · **Comunicação:** mista (interface in-process + domain events) · **Stack:** Java 21 + Spring Boot 3.3 + JPA/Hibernate + PostgreSQL 16.

## Princípios

- **Um único artefato implantável** (Modular Monolith) — sem microservices.
- Um package top-level por bounded context; só `api/` e interfaces exportadas são públicas.
- Comunicação cross-context **in-process**: chamada de interface para leitura síncrona; **domain event** para auditoria e propagação de status (ADR-003).
- Mapeamento de dados conforme ADR-001 (PE/MU → tabela filha ou JSONB).

---

## Estrutura de Packages

```
br.gov.sifap
├── beneficiary/                 # Contexto: Gestão de Beneficiário
│   ├── api/                     # BeneficiaryController, EligibilityController
│   ├── domain/                  # Beneficiary, Dependent, SocialProgram (entities/VOs)
│   ├── service/                 # BeneficiaryService, EligibilityService
│   ├── repository/              # BeneficiaryRepository, SocialProgramRepository
│   └── spi/                     # BeneficiaryQuery (interface PÚBLICA p/ outros contextos)
│
├── payment/                     # Contexto: Processamento de Pagamento
│   ├── api/                     # PaymentController, PayrollController
│   ├── domain/                  # Payment, PaymentDeduction, PaymentCorrection
│   ├── service/                 # BenefitCalculationService, DeductionService, PayrollService, CorrectionService
│   ├── repository/              # PaymentRepository
│   └── spi/                     # PaymentCommand (interface PÚBLICA — usada por Conciliação)
│
├── reconciliation/              # Contexto: Conciliação Bancária
│   ├── api/                     # ReconciliationController
│   ├── domain/                  # CnabReturnFile, ReconciliationItem
│   ├── service/                 # ReconciliationService, CnabImportService
│   └── repository/              # CnabStagingRepository
│
├── audit/                       # Contexto: Auditoria & Conformidade
│   ├── api/                     # AuditController
│   ├── domain/                  # AuditEvent (append-only, JSONB changes)
│   ├── service/                 # AuditService, AuditEventListener
│   └── repository/              # AuditEventRepository
│
└── shared/                      # Transversal
    ├── events/                  # AuditEventRecorded, BeneficiaryStatusChanged, DeductionTrimmed
    ├── exception/               # ValidationException, NotFoundException, ConflictException
    ├── money/                   # Money (BigDecimal scale=2, truncamento)
    └── security/                # OAuth2/JWT config, perfis ADM/OPR/CON/AUD/SUP
```

**Regra de visibilidade:** outros contextos só enxergam o package `spi/` (Service Provider Interface) e os eventos em `shared/events/`. `domain/`, `service/` e `repository/` são internos (reforçável com ArchUnit/Spring Modulith).

---

## Interfaces de Módulo (públicas)

### Gestão de Beneficiário — `beneficiary.spi.BeneficiaryQuery`

```java
public interface BeneficiaryQuery {
    Optional<BeneficiaryView> findByCpf(String cpf);            // REQ-SEC-001 (mascara fora)
    Optional<BeneficiaryView> findByNis(String nis);            // CONS-2
    EligibilityResult checkEligibility(String cpf, String programCode); // REQ-BEN-005/006/007
    Optional<SocialProgramView> getProgram(String programCode); // REQ-PAY-001 (fatores)
}
// DTOs (records, cruzam fronteira)
public record BeneficiaryView(String cpf, String name, String status, int dependents,
                              int regionCode, BigDecimal familyIncome, String programCode) {}
public record SocialProgramView(String code, String type, BigDecimal baseValue, BigDecimal adjustmentFactor) {}
public record EligibilityResult(boolean eligible, List<String> reasons) {}
```

### Processamento de Pagamento — `payment.spi.PaymentCommand`

```java
public interface PaymentCommand {
    Payment calculateBenefit(String cpf, int competence);      // REQ-PAY-001..009
    PayrollResult runMonthlyPayroll(int competence);           // REQ-PAY-010/011 (cálculo unificado)
    CorrectionResult applyRetroactiveCorrection(String cpf, int periodStart, int periodEnd); // REQ-PAY-012/013
    void updateStatusFromReconciliation(long paymentId, PaymentStatus status); // usado por Conciliação
    List<PaymentView> getHistory(String cpf);                  // REQ-SEC-001
}
```

### Conciliação Bancária — `reconciliation.spi` (não exporta para outros; consome PaymentCommand)

```java
public interface ReconciliationService {
    ImportResult importReturnFile(CnabFile file);              // REQ-REC-001
    ReconciliationReport reconcile(int competence);            // REQ-REC-001/002
}
```

### Auditoria — `audit.spi.AuditQuery` + listener de evento

```java
public interface AuditQuery {
    List<AuditEvent> queryTrail(AuditFilter filter);           // REQ-AUD-002 (inclui 'EX')
}
// Escrita: NÃO há método público de escrita — auditoria só persiste via evento (ADR-003)
@TransactionalEventListener
void on(AuditEventRecorded event);                              // REQ-AUD-001/003
```

---

## Comunicação Cross-Context

> **Escolha da equipe: mista.** Leitura síncrona via interface; auditoria e propagação de status via domain event (ADR-003).

| De → Para                | Mecanismo                                                   | Dados                                        | Requisito       |
| ------------------------ | ----------------------------------------------------------- | -------------------------------------------- | --------------- |
| Payment → Beneficiary    | Interface (`BeneficiaryQuery`)                              | cpf/programCode → DTOs de leitura            | REQ-PAY-001/003 |
| Reconciliation → Payment | Interface (`PaymentCommand.updateStatusFromReconciliation`) | paymentId + status                           | REQ-REC-001     |
| Todos → Audit            | Domain event `AuditEventRecorded`                           | quem/quando/ação/entidade/JSONB antes-depois | REQ-AUD-001/003 |
| Payment → Audit          | Domain event `DeductionTrimmed`                             | paymentId + solicitado/aplicado              | REQ-PAY-005     |
| Beneficiary → Payment    | Domain event `BeneficiaryStatusChanged` (opcional)          | cpf + novo status                            | REQ-PAY-003     |

Regras: Beneficiário é fonte de verdade de cadastro (Payment só lê); Auditoria é somente-escrita-por-evento e somente-leitura para consulta; eventos publicados **dentro da transação do agregado** (outbox / `@TransactionalEventListener`).

---

## Diagrama C4 Component (Level 3)

```mermaid
flowchart TD
  FE(["Next.js 15 Frontend<br/>(operadores CGPB/DEFIS)"])
  EXT(["Bancos · SIAFI<br/>(arquivos CNAB)"])
  DB[("PostgreSQL 16")]

  subgraph BEN["Container: beneficiary"]
    BEN_API["api/ BeneficiaryController<br/>EligibilityController"]
    BEN_SVC["service/ Beneficiary &<br/>Eligibility Service"]
    BEN_REPO["repository/"]
  end

  subgraph PAY["Container: payment"]
    PAY_API["api/ Payment &<br/>PayrollController"]
    PAY_SVC["service/ BenefitCalc ·<br/>Deduction · Payroll · Correction"]
    PAY_REPO["repository/"]
  end

  subgraph REC["Container: reconciliation"]
    REC_API["api/ ReconciliationController"]
    REC_SVC["service/ Reconciliation ·<br/>CnabImport"]
  end

  subgraph AUD["Container: audit"]
    AUD_API["api/ AuditController"]
    AUD_SVC["service/ AuditService ·<br/>AuditEventListener"]
    AUD_REPO["repository/ (append-only)"]
  end

  FE -->|HTTPS /api/v1| BEN_API
  FE -->|HTTPS /api/v1| PAY_API
  FE -->|HTTPS /api/v1| REC_API
  FE -->|HTTPS /api/v1| AUD_API
  EXT -->|arquivo CNAB| REC_API

  BEN_API --> BEN_SVC --> BEN_REPO --> DB
  PAY_API --> PAY_SVC --> PAY_REPO --> DB
  REC_API --> REC_SVC --> PAY_SVC
  AUD_API --> AUD_SVC --> AUD_REPO --> DB

  PAY_SVC -->|interface BeneficiaryQuery| BEN_SVC
  BEN_SVC -.->|event AuditEventRecorded| AUD_SVC
  PAY_SVC -.->|event AuditEventRecorded / DeductionTrimmed| AUD_SVC
  REC_SVC -.->|event AuditEventRecorded| AUD_SVC

  classDef ctx fill:#0f172a,stroke:#334155,color:#e2e8f0;
  classDef ext fill:#1e293b,stroke:#334155,color:#e2e8f0;
  class BEN_API,BEN_SVC,BEN_REPO,PAY_API,PAY_SVC,PAY_REPO,REC_API,REC_SVC,AUD_API,AUD_SVC,AUD_REPO ctx;
  class FE,EXT,DB ext;
```

---

## Modelo de Dados (tabelas por contexto — aplica ADR-001)

| Contexto    | Tabela                | Origem (DDM)              | Observação                                         |
| ----------- | --------------------- | ------------------------- | -------------------------------------------------- |
| beneficiary | `beneficiary`         | BENEFICIARIO (FNR 150)    | raiz; status enum A/S/C/I/D                        |
| beneficiary | `dependent`           | GRP-DEPENDENTE (PE)       | `@OneToMany`, máx 5 (REQ-BEN-003)                  |
| beneficiary | `social_program`      | PROGRAMA-SOCIAL (FNR 151) | valor-base já com FATOR-K                          |
| beneficiary | `program_value_range` | faixas MU/PE              | `@OneToMany`                                       |
| payment     | `payment`             | PAGAMENTO (FNR 152)       | máquina de estados (REQ-PAY-014)                   |
| payment     | `payment_deduction`   | descontos PE              | `@OneToMany` (tipos J/P/I/S/A/C)                   |
| payment     | `payment_correction`  | VLR-CORRECAO              | histórico IPCA                                     |
| audit       | `audit_event`         | AUDITORIA (FNR 153)       | append-only; `changes` **JSONB** (MU antes/depois) |

---

## Resumo de Endpoints (`/api/v1`)

| Método | Path                                               | Resumo                        | REQ                 |
| ------ | -------------------------------------------------- | ----------------------------- | ------------------- |
| POST   | `/api/v1/beneficiaries`                            | Inclui beneficiário           | REQ-BEN-001/002     |
| PUT    | `/api/v1/beneficiaries/{cpf}`                      | Altera beneficiário           | REQ-BEN-001         |
| GET    | `/api/v1/beneficiaries/{cpf}`                      | Consulta (CPF mascarado)      | REQ-SEC-001         |
| POST   | `/api/v1/beneficiaries/{cpf}/dependents`           | Inclui dependente (máx 5)     | REQ-BEN-003/004     |
| GET    | `/api/v1/beneficiaries/{cpf}/eligibility?program=` | Verifica elegibilidade        | REQ-BEN-005/006/007 |
| POST   | `/api/v1/social-programs`                          | Cadastra programa (FATOR-K)   | CADP-1              |
| POST   | `/api/v1/payments/calculate`                       | Calcula benefício avulso      | REQ-PAY-001..009    |
| POST   | `/api/v1/payroll/runs`                             | Roda folha mensal (unificada) | REQ-PAY-010/011     |
| POST   | `/api/v1/payments/corrections`                     | Correção retroativa IPCA      | REQ-PAY-012/013     |
| GET    | `/api/v1/payments?cpf=`                            | Histórico de pagamentos       | REQ-SEC-001         |
| POST   | `/api/v1/reconciliation/imports`                   | Importa retorno CNAB          | REQ-REC-001         |
| POST   | `/api/v1/reconciliation/runs`                      | Executa conciliação           | REQ-REC-001/002     |
| GET    | `/api/v1/audit-events`                             | Consulta trilha (inclui EX)   | REQ-AUD-002         |

> Status codes: 201 (criação), 200 (consulta), 409 (conflito CPF/duplicidade), 422 (validação), 403/401 (autorização — REQ-SEC-003).

---

## ADRs Relacionados

| ADR                                                    | Afeta                                               |
| ------------------------------------------------------ | --------------------------------------------------- |
| [ADR-001](ADRs/adr-001-mapeamento-adabas-jpa.md)       | Modelo de dados (tabelas filha vs JSONB)            |
| [ADR-002](ADRs/adr-002-calculo-pagamento-unificado.md) | `PaymentCommand` (cálculo unificado, Strangler Fig) |
| [ADR-003](ADRs/adr-003-auditoria-via-domain-event.md)  | Comunicação cross-context (auditoria por evento)    |

## Próximo passo

- Passagem **H2 → Estágio 3** (`@builder`): cada REQ vira teste de equivalência + implementação Java; o `openapi.yaml` é o contrato de partida.
- Validar EARS com a skill `ears-validate` e o design com ArchUnit/Spring Modulith antes do sign-off.
