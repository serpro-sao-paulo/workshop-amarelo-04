# Implementation Plan: Payment Processing

**Branch**: `002-payment-processing` | **Date**: 2026-06-10 | **Spec**: spec.md

**Input**: Feature specification from specs/002-payment-processing/spec.md

## Summary

Implementar o bounded context de **Processamento de Pagamento** do SIFAP 2.0: calculo do beneficio (formula multiplicativa), descontos com teto de 30% e excecao judicial, folha mensal unificada (mesmo calculo do avulso) e correcao retroativa por IPCA. Abordagem: servico de dominio unico de calculo/desconto (ADR-002), modelo JPA derivado do DDM PAGAMENTO com tabela filha para descontos (ADR-001), auditoria via domain event (ADR-003), e testes de equivalencia contra os cenarios do legado (CALCBENF/CALCDSCT) garantindo paridade financeira.

## Technical Context

**Language/Version**: Java 21 (records, sealed, pattern matching, virtual threads)

**Primary Dependencies**: Spring Boot 3.3, Spring Data JPA/Hibernate, Spring Modulith (fronteiras de modulo + eventos), Bean Validation, Flyway (migrations)

**Storage**: PostgreSQL 16

**Testing**: JUnit 5 + AssertJ (unit), Testcontainers (integracao com PostgreSQL real)

**Target Platform**: Linux server (container Docker)

**Project Type**: web-service (Modular Monolith) - esta feature e o modulo payment; frontend Next.js e tratado em feature separada

**Performance Goals**: folha mensal de ~3,8M pagamentos conclui em janela de ~4h (SC-005); processamento particionado/paralelo (virtual threads / chunking)

**Constraints**: valores monetarios em BigDecimal escala 2 com truncamento (paridade legado, nao arredondamento); lock por competencia durante a folha (FR-015); auditoria de truncamento de desconto (FR-005)

**Scale/Scope**: ~3,8M pagamentos/mes; 14 FRs do contexto Pagamento + 1 de concorrencia (FR-015); 4 entidades (Payment, PaymentDeduction, PaymentCorrection, MonetaryIndex) + leitura de SocialProgram via interface do contexto Beneficiario

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

> A .specify/memory/constitution.md esta como template nao preenchido. Na ausencia dela, aplico as regras de .github/copilot-instructions.md como constituicao efetiva do projeto.

| Principio (copilot-instructions) | Conformidade |
| --- | --- |
| Java 21 + records/sealed/pattern matching | OK - DTOs como records; DeductionType/PaymentStatus como enums/sealed |
| @Transactional so na camada de service | OK planejado |
| Validacao na borda com @Valid + Bean Validation | OK nos controllers (feature de API) |
| Nunca null de metodos publicos - usar Optional | OK |
| Testes obrigatorios para logica de negocio (TDD) | OK testes de equivalencia primeiro (red-green) |
| Nunca expor dados sensiveis (CPF) em logs - mascarar | OK CPF nao logado em texto puro |
| SQL so via JPA/JPQL (sem concatenacao) | OK |
| Rastreabilidade source_legacy em cada requisito | OK todos os FRs |

**Resultado:** PASS. Nenhuma violacao a justificar.

## Project Structure

### Documentation (this feature)

```text
specs/002-payment-processing/
- plan.md              # Este arquivo
- research.md          # Fase 0
- data-model.md        # Fase 1
- quickstart.md        # Fase 1
- contracts/           # Fase 1 (OpenAPI do modulo payment)
- tasks.md             # Fase 2 (/speckit.tasks - NAO criado aqui)
```

### Source Code (repository root)

```text
backend/
  src/main/java/br/gov/sifap/payment/
    api/            # PaymentController, PayrollController (REST /api/v1)
    domain/         # Payment, PaymentDeduction, PaymentCorrection, MonetaryIndex,
                    #   DeductionType (enum), PaymentStatus (enum), Money (VO)
    service/        # BenefitCalculationService, DeductionService,
                    #   PayrollService, CorrectionService
    repository/     # PaymentRepository, MonetaryIndexRepository
    spi/            # PaymentCommand (interface publica do modulo)
  src/main/resources/db/migration/   # Flyway: V*__payment_*.sql
  src/test/java/br/gov/sifap/payment/
    equivalence/    # Testes de equivalencia vs legado (CALCBENF/CALCDSCT)
    integration/    # Testcontainers (folha, lock, correcao IPCA)
    unit/           # Servicos de dominio
```

**Structure Decision**: web-service / Modular Monolith. Esta feature entrega o modulo payment sob br.gov.sifap.payment, com fronteira reforcada por Spring Modulith. O contexto Beneficiario e consumido via interface BeneficiaryQuery (stub nesta feature ate a feature beneficiary existir). O frontend Next.js fica fora do escopo desta feature.

## Complexity Tracking

> Sem violacoes de constituicao. Nada a justificar.

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| - | - | - |
