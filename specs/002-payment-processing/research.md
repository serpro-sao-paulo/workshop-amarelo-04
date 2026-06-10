# Phase 0 — Research: Payment Processing

**Feature**: 002-payment-processing · **Date**: 2026-06-10

> Esta feature herda decisões do Estágio 2 (ADRs 001–003) e das 3 clarificações do spec. Não há `NEEDS CLARIFICATION` remanescente. Abaixo, as decisões técnicas consolidadas.

## R1 — Estratégia de mapeamento dos descontos (PE) e índice IPCA

- **Decisão**: descontos do beneficiário (grupo PE) → tabela filha `payment_deduction` (`@OneToMany`); índice IPCA → tabela própria `monetary_index`.
- **Rationale**: ADR-001 (filtra por item → tabela filha) e clarificação Q2 (IPCA em tabela do banco, sem dependência externa). Corrige o legado hardcoded (MYS-003).
- **Alternativas consideradas**: JSONB para descontos (rejeitado — o legado filtra por tipo/vigência); API externa IBGE/BCB em runtime (rejeitado na Q2 — acoplamento desnecessário para o MVP).

## R2 — Cálculo unificado (avulso × folha)

- **Decisão**: um único `BenefitCalculationService` + `DeductionService`; tanto o cálculo avulso quanto `PayrollService.runMonthlyPayroll` os consomem.
- **Rationale**: ADR-002; resolve a duplicação legada (MYS-013/014) em que `BATCHPGT` reimplementava o cálculo e não aplicava `CALCDSCT`.
- **Alternativas consideradas**: preservar a duplicação legada (rejeitado — congelaria o defeito de a folha não aplicar descontos reais).
- **Risco/mitigação**: valores líquidos da folha podem mudar vs legado → Strangler Fig com shadow run + reconciliação antes do corte.

## R3 — Precisão monetária

- **Decisão**: `BigDecimal` escala 2, `RoundingMode.DOWN` (truncamento), encapsulado num VO `Money`.
- **Rationale**: paridade exata com o legado (MYS-001 / BENF-11 / DSCT-6 truncam, não arredondam). `double` é proibido para dinheiro.
- **Alternativas consideradas**: `HALF_EVEN` (rejeitado — diverge do legado e quebra os testes de equivalência).

## R4 — Auditoria de eventos (truncamento, geração)

- **Decisão**: publicar domain events (`DeductionTrimmed`, `PaymentGenerated`) via `@TransactionalEventListener`; o módulo `audit` persiste.
- **Rationale**: ADR-003; o legado não auditava o truncamento (correção de conformidade, FR-005).
- **Alternativas consideradas**: escrita direta na tabela de auditoria (rejeitado — viola propriedade de dados do contexto Auditoria).

## R5 — Concorrência da folha (lock por competência)

- **Decisão**: lock pessimista/advisory por competência durante `runMonthlyPayroll`; cálculo avulso para a mesma competência retorna 409 enquanto a folha roda.
- **Rationale**: clarificação Q3; protege a integridade do hub de dados PAGAMENTO (contenção sinalizada no Estágio 1). Implementação: `pg_advisory_xact_lock(competence)` ou tabela `payroll_run` com status + constraint.
- **Alternativas consideradas**: permitir concorrência confiando só na idempotência (rejeitado na Q3 — risco financeiro).

## R6 — Desempenho da folha (janela 4h)

- **Decisão**: processamento em chunks paralelos com virtual threads do Java 21; leitura paginada por descritor (paridade com a leitura ordenada do legado); commit por lote.
- **Rationale**: clarificação Q1 (~3,8M pagamentos em ~4h, paridade legado).
- **Alternativas consideradas**: processamento sequencial puro (rejeitado — não cabe na janela); paralelismo agressivo <1h (adiado — não exigido).

## R7 — Estratégia de testes de equivalência

- **Decisão**: tabela de casos (golden) derivada dos cenários confirmados do catálogo de regras, comparando o resultado Java com o esperado do `.NSN` (`CALCBENF`/`CALCDSCT`), por `source_legacy`.
- **Rationale**: o objetivo do Estágio 3 é paridade comprovada, não reimplementação livre. Casos: teto 30%, judicial sem teto, contribuição progressiva, 13º, abono, líquido≥0, truncamento.
- **Alternativas consideradas**: só testes unitários sem referência ao legado (rejeitado — perde a rastreabilidade que o workshop exige).

## Resumo

Nenhum item em aberto. Todas as decisões rastreiam para ADRs ou clarificações registradas. Pronto para a Fase 1 (design & contratos).
