# Feature Specification: Payment Processing

**Feature Branch**: `002-payment-processing`

**Created**: 2026-06-10

**Status**: Draft

**Input**: User description: "Payment Processing bounded context: benefit calculation with multiplicative factors, deductions with 30% cap and judicial exception, unified monthly payroll, and retroactive IPCA correction. Derived from REQ-PAY-001..014 in 02-spec-moderna/SPECIFICATION.md"

> Esta feature recorta o **bounded context de Processamento de Pagamento** (02-spec-moderna/bounded-contexts.md, H2). Todos os requisitos abaixo derivam dos REQ-PAY da 02-spec-moderna/SPECIFICATION.md, com rastreabilidade source_legacy para o legado SIFAP e para os ADRs 001-003.

## Clarifications

### Session 2026-06-10

- Q: Qual e o alvo de desempenho da folha mensal (~3,8M pagamentos)? -> A: Janela de ~4h (paridade com o legado); design para processamento particionado/paralelo.
- Q: Qual e a fonte do indice IPCA usado na correcao retroativa? -> A: Tabela de indices no proprio banco (PostgreSQL), populada por carga administrativa - sem dependencia externa em runtime.
- Q: O que ocorre se um calculo avulso for disparado durante a folha da mesma competencia? -> A: A folha trava (lock) a competencia enquanto roda; calculos avulsos para a mesma competencia sao rejeitados com conflito (409) ate a folha terminar.

## User Scenarios & Testing _(mandatory)_

### User Story 1 - Calcular o valor do beneficio mensal (Priority: P1)

Um operador da CGPB solicita o calculo do beneficio de um beneficiario para uma competencia. O sistema computa o valor bruto aplicando os fatores regional, familiar, de renda e de idade sobre o valor-base do programa, mais o reajuste, e produz um pagamento com bruto, descontos e liquido.

**Why this priority**: E o nucleo financeiro do SIFAP - sem o calculo correto, nada mais do contexto tem valor. Reproduz a regra de 29 anos do CALCBENF.

**Independent Test**: Pode ser testado isoladamente fornecendo um beneficiario ativo e uma competencia, verificando que o bruto e o produto dos 5 fatores x (1+reajuste), truncado a 2 casas.

**Acceptance Scenarios**:

1. **Given** beneficiario ativo com fatores conhecidos, **When** calcular o beneficio, **Then** o valor bruto e VLR-BASE x FATOR-REG x FATOR-FAM x FATOR-RND x FATOR-IDADE x (1+REAJUSTE), truncado.
2. **Given** um valor calculado de 125,567, **When** truncar, **Then** o resultado e 125,56 (nao arredondado).
3. **Given** beneficiario nao ativo, **When** calcular, **Then** o sistema rejeita e nao gera pagamento.

---

### User Story 2 - Aplicar descontos com teto de 30% e excecao judicial (Priority: P1)

Ao gerar um pagamento, o sistema aplica os descontos do beneficiario, limitando o total de descontos nao judiciais a 30% do valor bruto; descontos judiciais nao tem teto. Quando ha truncamento, registra um evento de auditoria.

**Why this priority**: Regra financeira critica. Erro causa pagamento indevido ou retencao ilegal. Corrige o defeito legado em que a folha nao aplicava CALCDSCT.

**Independent Test**: Pode ser testado com um pagamento bruto fixo e diferentes combinacoes de descontos, verificando o teto e a excecao judicial.

**Acceptance Scenarios**:

1. **Given** bruto R$ 1000 e desconto nao judicial R$ 400, **When** aplicar descontos, **Then** o desconto aplicado e R$ 300 (truncado em 30%).
2. **Given** bruto R$ 1000 e desconto judicial R$ 500, **When** aplicar descontos, **Then** o desconto aplicado e R$ 500 (sem teto).
3. **Given** truncamento ocorreu, **When** concluir, **Then** existe um evento de auditoria com o valor solicitado e o aplicado.

---

### User Story 3 - Executar a folha de pagamento mensal unificada (Priority: P2)

No 1o dia util do mes, o sistema processa a folha de todos os beneficiarios ativos, gerando um pagamento por beneficiario usando exatamente o mesmo calculo do avulso (incluindo os descontos completos), de forma idempotente por competencia.

**Why this priority**: E o processo de producao que paga ~3,8M de beneficios/mes. Depende das User Stories 1 e 2. Unifica o calculo (ADR-002), eliminando a duplicacao legada.

**Independent Test**: Pode ser testado com um conjunto de beneficiarios ativos e suspensos, verificando contagem de pagamentos gerados e ausencia de duplicatas ao rodar duas vezes.

**Acceptance Scenarios**:

1. **Given** 10 beneficiarios ativos e 2 suspensos, **When** rodar a folha, **Then** sao gerados 10 pagamentos.
2. **Given** o mesmo beneficiario e competencia, **When** comparar o calculo da folha com o avulso, **Then** o bruto e o liquido sao iguais.
3. **Given** a folha ja rodada na competencia, **When** rodar de novo, **Then** nenhum pagamento e duplicado.

---

### User Story 4 - Aplicar correcao retroativa por IPCA (Priority: P3)

Um operador solicita a correcao retroativa de pagamentos de um periodo. O sistema recalcula pelo indice IPCA acumulado obtido de fonte configuravel, corrigindo so registros ainda nao corrigidos e somente quando a diferenca e positiva; falha explicitamente se nao houver indice.

**Why this priority**: Funcionalidade pontual de correcao. Importante, mas nao bloqueia a folha mensal. Corrige o bug legado da tabela IPCA hardcoded (MYS-003).

**Independent Test**: Pode ser testado com pagamentos de competencias com e sem indice disponivel, verificando idempotencia e a falha explicita.

**Acceptance Scenarios**:

1. **Given** registro ja corrigido, **When** corrigir, **Then** e ignorado.
2. **Given** diferenca <= 0, **When** corrigir, **Then** nao atualiza.
3. **Given** competencia sem indice IPCA, **When** corrigir, **Then** o sistema falha com erro e nao grava.

---

### Edge Cases

- O que acontece quando os descontos excedem o bruto? O valor liquido e registrado como zero (nunca negativo).
- Como o sistema trata a competencia de dezembro? Calcula o 13o (VLR-BASE x FATOR-REG x FATOR-IDADE, tipo 'D') e, para programa assistencial ('A'), adiciona abono natalino de 15%.
- O que acontece com competencia invalida (mes < 1 ou > 12)? Rejeitada.
- O que acontece se a regiao do beneficiario estiver fora da tabela (1-25)? Usa fator regional 1,0000.
- O que acontece se um calculo avulso for disparado para uma competencia cuja folha esta em execucao? O sistema rejeita com conflito (409) ate a folha concluir (lock por competencia).

## Requirements _(mandatory)_

### Functional Requirements

- **FR-001 (REQ-PAY-001)**: O sistema MUST calcular o valor bruto do beneficio como VLR-BASE x FATOR-REG x FATOR-FAM x FATOR-RND x FATOR-IDADE x (1+FATOR-REAJUSTE), truncado a 2 casas. source_legacy: CALCBENF.NSN#L225
- **FR-002 (REQ-PAY-002)**: O sistema MUST aplicar o fator de renda por faixa (<=300=1,0; <=600=0,85; <=1000=0,70; <=1500=0,55; acima=0,40). source_legacy: CALCBENF.NSN#L120
- **FR-003 (REQ-PAY-003)**: O sistema MUST gerar pagamento somente para beneficiario com status ativo ('A'). source_legacy: CALCBENF.NSN#L160, BATCHPGT.NSN#L189
- **FR-004 (REQ-PAY-004)**: O sistema MUST limitar o total de descontos nao judiciais a 30% do bruto (truncando), sem teto para descontos judiciais. source_legacy: CALCDSCT.NSN#L165
- **FR-005 (REQ-PAY-005)**: O sistema MUST registrar evento de auditoria quando o total de descontos for truncado ao teto. source_legacy: [GREENFIELD] correcao de conformidade (MYS-002, ADR-003)
- **FR-006 (REQ-PAY-006)**: O sistema MUST aplicar contribuicao social progressiva (<=500=3%, <=1000=5%, <=2000=7%, acima=9%). source_legacy: CALCDSCT.NSN#L58
- **FR-007 (REQ-PAY-007)**: O sistema MUST, em dezembro, incluir uma parcela de 13o identificada pelo tipo 'D'. source_legacy: CALCBENF.NSN#L242
- **FR-008 (REQ-PAY-008)**: O sistema MUST adicionar abono natalino de 15% onde o programa for assistencial ('A') e a competencia for dezembro. source_legacy: CALCBENF.NSN#L250
- **FR-009 (REQ-PAY-009)**: O sistema MUST registrar o valor liquido como zero quando bruto menos descontos for negativo. source_legacy: CALCBENF.NSN#L266
- **FR-010 (REQ-PAY-010)**: O sistema MUST produzir, na folha mensal, o mesmo valor de beneficio e descontos que o calculo avulso para o mesmo beneficiario e competencia. source_legacy: BATCHPGT.NSN#L240, ADR-002
- **FR-011 (REQ-PAY-011)**: O sistema MUST NAO gerar pagamento duplicado quando ja existir pagamento na competencia. source_legacy: BATCHPGT.NSN#L197
- **FR-012 (REQ-PAY-012)**: O sistema MUST aplicar correcao retroativa por IPCA acumulado obtido de uma tabela de indices no proprio banco (populada por carga administrativa), so em registros nao corrigidos e com diferenca positiva. source_legacy: CALCCORR.NSN#L128, MYS-003
- **FR-013 (REQ-PAY-013)**: O sistema MUST falhar explicitamente quando nao houver indice IPCA para a competencia. source_legacy: [GREENFIELD] correcao de bug (MYS-003)
- **FR-014 (REQ-PAY-014)**: O sistema MUST representar o pagamento por maquina de estados explicita, com estado inicial "gerado". source_legacy: BATCHPGT.NSN#L330
- **FR-015**: O sistema MUST travar a competencia enquanto a folha mensal estiver em execucao, rejeitando calculos avulsos para a mesma competencia com conflito (409) ate a folha concluir. source_legacy: [GREENFIELD] integridade de concorrencia sobre PAGAMENTO (contencao sinalizada no Estagio 1)

### Key Entities _(include if feature involves data)_

- **Payment (pagamento)**: registro de pagamento de um beneficiario numa competencia - bruto, descontos, liquido, tipo (N/D), estado. Origem: DDM PAGAMENTO (FNR 152).
- **PaymentDeduction (desconto)**: item de desconto aplicado a um pagamento - tipo (J/P/I/S/A/C), valor. Tabela filha (@OneToMany, ADR-001).
- **PaymentCorrection (correcao)**: registro de correcao retroativa de um pagamento - valor corrigido, indice, data.
- **MonetaryIndex (indice IPCA)**: indice mensal por competencia (ano/mes -> valor), armazenado em tabela propria e alimentado por carga administrativa. Substitui a tabela hardcoded legada.
- **SocialProgram (programa, lido do contexto Beneficiario)**: valor-base (ja com FATOR-K), tipo, fator de reajuste.

## Success Criteria _(mandatory)_

### Measurable Outcomes

- **SC-001**: O calculo de um beneficio avulso e o da folha produzem valores identicos (bruto e liquido) para o mesmo beneficiario e competencia em 100% dos casos testados.
- **SC-002**: Os testes de equivalencia contra os cenarios do legado (CALCBENF/CALCDSCT) passam em 100% para os casos confirmados do catalogo.
- **SC-003**: A folha mensal e idempotente - rodar duas vezes a mesma competencia nao gera nenhuma duplicata.
- **SC-004**: Nenhum desconto nao judicial aplicado excede 30% do bruto, e todo truncamento gera exatamente um registro de auditoria.
- **SC-005**: A folha mensal completa (~3,8M pagamentos) conclui dentro de uma janela de processamento de 4 horas (paridade com o legado).
- **SC-006**: Durante a execucao da folha de uma competencia, 100% das tentativas de calculo avulso para a mesma competencia sao rejeitadas com conflito (sem escrita concorrente em PAGAMENTO).

## Assumptions

- O contexto Beneficiario (cadastro, elegibilidade, programa) ja existe e e acessado por interface de leitura (BeneficiaryQuery); esta feature nao escreve em BENEFICIARIO.
- Valores monetarios usam BigDecimal escala 2 com truncamento (paridade com o legado, nao arredondamento matematico).
- As aliquotas de contribuicao (3/5/7/9%) e o limite de 5 dependentes foram confirmados pelo gestor (misterios resolvidos em 10/06/2026).
- O indice IPCA vira de uma tabela de indices no proprio banco (PostgreSQL), populada por carga administrativa - sem dependencia externa em runtime.
- A migracao segue Strangler Fig: a folha unificada roda em modo shadow contra a folha legada antes do corte (ADR-002).
- A folha mensal deve concluir dentro de uma janela de ~4h, o que orienta o design para processamento em lote particionado/paralelo (nao processamento sequencial puro).
