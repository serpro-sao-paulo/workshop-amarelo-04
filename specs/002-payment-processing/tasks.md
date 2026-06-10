# Tasks: Payment Processing

**Feature**: 002-payment-processing · **Branch**: `002-payment-processing`
**Input**: [plan.md](plan.md) · [spec.md](spec.md) · [data-model.md](data-model.md) · [research.md](research.md) · [contracts/payment-api.yaml](contracts/payment-api.yaml) · [quickstart.md](quickstart.md)

> Organizado por **user story** (P1→P3), com **testes de equivalência primeiro** (TDD, paridade com o legado). `[P]` = paralelizável (arquivos diferentes, sem dependência pendente). Caminhos base: `backend/src/main/java/br/gov/sifap/payment/` e `backend/src/test/java/br/gov/sifap/payment/`.

## Convenções

- Todo commit cita o **FR/REQ-ID** e o **`source_legacy`**.
- Dinheiro: `BigDecimal` escala 2, `RoundingMode.DOWN` (truncamento).
- Testes de equivalência comparam o resultado Java com o cenário confirmado do legado (`CALCBENF`/`CALCDSCT`).

---

## Phase 1: Setup

- [x] T001 Inicializar o módulo backend Maven com Java 21 + Spring Boot 3.3 em `backend/pom.xml`
- [ ] T002 Criar a estrutura de packages `br.gov.sifap.payment/{api,domain,service,repository,spi}` e `shared/{events,exception,money}` em `backend/src/main/java/`
- [x] T003 [P] Configurar `application.yml`
- [x] T004 [P] Configurar `docker-compose.yml` com PostgreSQL 16 na raiz
- [x] T005 [P] Configurar base de testes com Testcontainers em `AbstractIntegrationTest.java`

## Phase 2: Foundational (bloqueia todas as user stories)

- [ ] T006 Criar o VO `Money` (BigDecimal escala 2, RoundingMode.DOWN) em `backend/src/main/java/br/gov/sifap/payment/domain/Money.java` — R3
- [ ] T007 [P] Criar enum `DeductionType` (J/P/I/S/A/C) em `backend/src/main/java/br/gov/sifap/payment/domain/DeductionType.java`
- [ ] T008 [P] Criar enum `PaymentStatus` (GENERATED, CONFIRMED, REJECTED) com transições válidas em `backend/src/main/java/br/gov/sifap/payment/domain/PaymentStatus.java` — FR-014
- [ ] T009 Criar entidades JPA `Payment`, `PaymentDeduction` (@OneToMany), `PaymentCorrection` em `backend/src/main/java/br/gov/sifap/payment/domain/` — data-model.md, ADR-001
- [ ] T010 [P] Criar entidades `MonetaryIndex` e `PayrollRun` em `backend/src/main/java/br/gov/sifap/payment/domain/`
- [ ] T011 Criar migration Flyway `V1__payment_schema.sql` (tabelas payment, payment_deduction, payment_correction, monetary_index, payroll_run; unique (cpf,competence)) em `backend/src/main/resources/db/migration/`
- [ ] T012 [P] Criar `PaymentRepository` e `MonetaryIndexRepository` em `backend/src/main/java/br/gov/sifap/payment/repository/`
- [ ] T013 [P] Definir a interface SPI `BeneficiaryQuery` (lida do contexto Beneficiário) + stub de teste em `backend/src/main/java/br/gov/sifap/payment/spi/BeneficiaryQuery.java`
- [ ] T014 [P] Definir os domain events `DeductionTrimmed` e `PaymentGenerated` em `backend/src/main/java/br/gov/sifap/payment/../shared/events/` — ADR-003
- [ ] T015 Construir a tabela de casos golden (cenários do legado) em `backend/src/test/resources/equivalence/calc-cases.csv` — R7

**Checkpoint**: domínio, persistência e fixtures prontos para as user stories.

---

## Phase 3: User Story 1 — Calcular o valor do benefício (P1) 🎯 MVP

**Goal**: produzir o valor bruto do benefício pela fórmula multiplicativa, truncado, só para beneficiário ativo.
**Independent Test**: dado um beneficiário ativo com fatores conhecidos, o bruto = produto dos 5 fatores × (1+reajuste), truncado; suspenso → rejeitado.

- [ ] T016 [P] [US1] Teste de equivalência do cálculo do benefício (fatores regional/familiar/renda/idade + reajuste, truncamento 125,567→125,56) em `backend/src/test/java/br/gov/sifap/payment/equivalence/BenefitCalculationEquivalenceTest.java` — FR-001/002, CALCBENF.NSN#L225
- [ ] T017 [P] [US1] Teste de rejeição de beneficiário não ativo em `backend/src/test/java/br/gov/sifap/payment/unit/BenefitCalculationStatusTest.java` — FR-003, CALCBENF.NSN#L160
- [ ] T018 [US1] Implementar `BenefitCalculationService` (fator renda por faixa, fator idade, 13º, abono, líquido≥0) em `backend/src/main/java/br/gov/sifap/payment/service/BenefitCalculationService.java` — FR-001/002/007/008/009
- [ ] T019 [US1] Implementar `PaymentCommand.calculateBenefit` no service, lendo programa via `BeneficiaryQuery`, persistindo Payment com status GENERATED em `backend/src/main/java/br/gov/sifap/payment/service/PaymentService.java` — FR-014
- [ ] T020 [US1] Expor `POST /api/v1/payments/calculate` no `PaymentController` (validação Bean Validation, 200/422) em `backend/src/main/java/br/gov/sifap/payment/api/PaymentController.java`
- [ ] T021 [P] [US1] Expor `GET /api/v1/payments?cpf=` (histórico) no `PaymentController`

**Checkpoint**: US1 testável de ponta a ponta — MVP entrega o cálculo do benefício.

---

## Phase 4: User Story 2 — Descontos com teto de 30% e exceção judicial (P1)

**Goal**: aplicar descontos limitando não judiciais a 30% do bruto (trunca), judicial sem teto, com auditoria de truncamento.
**Independent Test**: bruto R$1000 + 'I' R$400 → R$300; 'J' R$500 → R$500; truncamento → 1 evento de auditoria.

- [ ] T022 [P] [US2] Teste de equivalência do teto de 30% e exceção judicial (casos I/J/mix) em `backend/src/test/java/br/gov/sifap/payment/equivalence/DeductionCapEquivalenceTest.java` — FR-004, CALCDSCT.NSN#L165
- [ ] T023 [P] [US2] Teste de equivalência da contribuição social progressiva (3/5/7/9%) em `backend/src/test/java/br/gov/sifap/payment/equivalence/ContributionEquivalenceTest.java` — FR-006, CALCDSCT.NSN#L58
- [ ] T024 [US2] Implementar `DeductionService` (teto 30% truncado, judicial sem teto, contribuição progressiva) em `backend/src/main/java/br/gov/sifap/payment/service/DeductionService.java` — FR-004/006
- [ ] T025 [US2] Publicar evento `DeductionTrimmed` no truncamento (via @TransactionalEventListener) e persistir descontos como `payment_deduction` — FR-005, ADR-003
- [ ] T026 [US2] Integrar `DeductionService` ao `calculateBenefit` (descontos refletem no líquido) em `PaymentService`
- [ ] T027 [P] [US2] Teste de integração verificando 1 evento de auditoria por truncamento em `backend/src/test/java/br/gov/sifap/payment/integration/DeductionAuditIT.java` — SC-004

**Checkpoint**: US1 + US2 entregam cálculo completo com descontos corretos e auditados.

---

## Phase 5: User Story 3 — Folha mensal unificada (P2)

**Goal**: processar a folha de ativos com o mesmo cálculo do avulso, idempotente, com lock por competência.
**Independent Test**: 10 ativos + 2 suspensos → 10 pagamentos; folha == avulso; rodar 2× sem duplicata; avulso concorrente → 409.

- [ ] T028 [P] [US3] Teste de integração: 10 ativos + 2 suspensos geram 10 pagamentos em `backend/src/test/java/br/gov/sifap/payment/integration/PayrollGenerationIT.java` — FR-010, BATCHPGT.NSN#L189
- [ ] T029 [P] [US3] Teste de equivalência folha == avulso (mesmo bruto/líquido) em `backend/src/test/java/br/gov/sifap/payment/equivalence/PayrollUnifiedCalcTest.java` — SC-001, ADR-002
- [ ] T030 [P] [US3] Teste de idempotência (2 execuções, sem duplicata) em `backend/src/test/java/br/gov/sifap/payment/integration/PayrollIdempotencyIT.java` — FR-011
- [ ] T031 [P] [US3] Teste de lock por competência (avulso concorrente → 409) em `backend/src/test/java/br/gov/sifap/payment/integration/PayrollLockIT.java` — FR-015, SC-006
- [ ] T032 [US3] Implementar `PayrollService.runMonthlyPayroll` consumindo `BenefitCalculationService`+`DeductionService` (cálculo unificado), processamento em chunks/virtual threads em `backend/src/main/java/br/gov/sifap/payment/service/PayrollService.java` — FR-010, R6
- [ ] T033 [US3] Implementar idempotência via unique (cpf,competence) e skip de já existentes — FR-011
- [ ] T034 [US3] Implementar lock por competência (`pg_advisory_xact_lock` + tabela `payroll_run`); rejeitar avulso com 409 enquanto RUNNING — FR-015, R5
- [ ] T035 [US3] Expor `POST /api/v1/payroll/runs` no `PayrollController` (202/409) em `backend/src/main/java/br/gov/sifap/payment/api/PayrollController.java`

**Checkpoint**: a folha de produção roda com paridade e segurança de concorrência.

---

## Phase 6: User Story 4 — Correção retroativa por IPCA (P3)

**Goal**: corrigir pagamentos por IPCA acumulado de tabela própria, idempotente, com falha explícita sem índice.
**Independent Test**: período com índice + diferença positiva → atualiza; já corrigido → ignora; sem índice → 422.

- [ ] T036 [P] [US4] Teste de equivalência do índice IPCA acumulado em `backend/src/test/java/br/gov/sifap/payment/equivalence/CorrectionEquivalenceTest.java` — FR-012, CALCCORR.NSN#L128
- [ ] T037 [P] [US4] Teste de idempotência + diferença positiva (já corrigido/≤0 não atualiza) em `backend/src/test/java/br/gov/sifap/payment/unit/CorrectionRulesTest.java` — FR-012
- [ ] T038 [P] [US4] Teste de falha explícita sem índice (422) em `backend/src/test/java/br/gov/sifap/payment/integration/CorrectionMissingIndexIT.java` — FR-013
- [ ] T039 [US4] Implementar `CorrectionService` (lê `MonetaryIndex`, acumula, corrige só não corrigidos com diff>0, falha sem índice) em `backend/src/main/java/br/gov/sifap/payment/service/CorrectionService.java` — FR-012/013
- [ ] T040 [US4] Expor `POST /api/v1/payments/corrections` no `PaymentController` (200/422)

**Checkpoint**: todas as 4 user stories implementadas e testadas independentemente.

---

## Phase 7: Polish & Cross-Cutting

- [ ] T041 [P] Teste de fronteira de módulo (Spring Modulith) garantindo que `domain/service/repository` não são acessados de fora em `backend/src/test/java/br/gov/sifap/payment/ModularityTest.java`
- [ ] T042 [P] Validar o esqueleto OpenAPI contra os endpoints implementados (springdoc) — contracts/payment-api.yaml
- [ ] T043 [P] Garantir que nenhum log expõe CPF em texto puro (mascaramento) — REQ-SEC-001
- [ ] T044 Rodar o quickstart.md ponta a ponta e checar SC-001..SC-006
- [ ] T045 [P] Documentar o procedimento de shadow run / reconciliação (Strangler Fig, ADR-002) em `backend/README.md`
- [ ] T046 [P] Teste de desempenho/carga da folha mensal validando a janela de ~4h (dataset representativo, ex.: amostra escalada) em `backend/src/test/java/br/gov/sifap/payment/integration/PayrollPerformanceIT.java` — **SC-005** (remediação G1). Se execução de 3,8M for inviável no CI, medir throughput por chunk e extrapolar; marcar como `@Tag("perf")` fora do gate padrão.
- [ ] T047 [P] [US1] Testes de equivalência para 13º (dezembro), abono natalino (programa 'A') e líquido não negativo em `backend/src/test/java/br/gov/sifap/payment/equivalence/DecemberAndNetEquivalenceTest.java` — FR-007/008/009, CALCBENF.NSN#L242/L250/L266 (remediação G2)

---

## Dependencies & Execution Order

- **Setup (T001–T005)** → **Foundational (T006–T015)** → user stories.
- **US1 (P1)** é o MVP e não depende das demais.
- **US2 (P1)** depende de US1 (integra descontos ao cálculo).
- **US3 (P2)** depende de US1+US2 (folha usa o cálculo unificado).
- **US4 (P3)** depende do Foundational (MonetaryIndex), independente de US3.
- **Polish (T041–T045)** por último.

## Parallel Opportunities

- Setup: T003, T004, T005 em paralelo.
- Foundational: T007, T008, T010, T012, T013, T014 em paralelo (arquivos distintos).
- Dentro de cada user story, os testes `[P]` (T016/T017, T022/T023, T028–T031, T036–T038) rodam em paralelo antes da implementação.

## Implementation Strategy

1. **MVP = US1** (cálculo do benefício) — entregável e demonstrável sozinho.
2. Incremento US2 (descontos) → US3 (folha) → US4 (correção).
3. TDD: escrever os testes de equivalência `[P]` antes da implementação de cada story (red-green).
4. Cada PR pequeno, 1 story por vez, com `source_legacy` no commit.

## Notas de Format Validation

- Todas as tarefas seguem `- [ ] T0NN [P?] [US?] descrição com caminho de arquivo`.
- Setup/Foundational/Polish sem label de story; user stories com `[US1..US4]`.
