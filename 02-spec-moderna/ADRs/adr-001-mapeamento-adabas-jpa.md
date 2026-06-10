<!-- markdownlint-disable MD013 MD025 MD026 MD028 MD029 MD034 MD040 MD051 MD060 -->

# ADR-001: Estratégia de mapeamento Adabas (MU/PE) para JPA/PostgreSQL

**Data**: 2026-06-10
**Status**: Aceita
**Decisores**: @architect + equipe (Estágio 2)

## Contexto

Os 4 DDMs do SIFAP usam construtos do Adabas que **não existem em PostgreSQL relacional puro**: campos **PE** (periodic group — grupo repetitivo) e **MU** (multiple-value — array). Mapeá-los errado gera retrabalho no Estágio 3. Casos reais encontrados no Estágio 1:

- `BENEFICIARIO.GRP-DEPENDENTE` — **PE, máx. 10 ocorrências** (CPF, nome, nascimento, parentesco, situação, deficiência do dependente). Fonte: [BENEFICIARIO.ddm](../../01-arqueologia/legado-sifap/adabas-ddms/BENEFICIARIO.ddm). Regras em CADDEPEND ([CADDEPEND.NSN#L100](../../01-arqueologia/legado-sifap/natural-programs/CADDEPEND.NSN#L100)).
- `BENEFICIARIO.GRP-DEPENDENTE` é **consultado e filtrado por item** (vigência, duplicidade de CPF) — não é um blob opaco.
- `AUDITORIA` — campos **MU** `CAMPO-ALTERADO-ANT/DEP` e `VALOR-ANTERIOR/POSTERIOR` (máx. 20 cada). Fonte: [AUDITORIA.ddm](../../01-arqueologia/legado-sifap/adabas-ddms/AUDITORIA.ddm). Registro **imutável** (append-only), retenção legal 10 anos.
- Os descontos do beneficiário (grupo PE em `CALCDSCT`) são **iterados e filtrados por vigência/tipo** ([CALCDSCT.NSN#L110](../../01-arqueologia/legado-sifap/natural-programs/CALCDSCT.NSN#L110)).

Precisamos de uma regra consistente: **quando** PE/MU vira tabela filha (`@OneToMany`) e **quando** vira coluna `JSONB` (`@JdbcTypeCode(SqlTypes.JSON)`).

## Opções Consideradas

### Opção 1: Tudo em tabela filha (`@OneToMany` / `@ElementCollection`)

- **Descrição**: cada PE/MU vira uma tabela relacional separada com FK para o pai (ex.: `dependent`, `payment_deduction`, `audit_event_change`).
- **Vantagens**:
  - Consultável/filtrável por item via SQL e índices — combina com como o legado **itera** dependentes e descontos.
  - Integridade referencial e constraints por linha (NOT NULL, CHECK).
  - Natural para JPA com `@OneToMany` + entidade embutida.
- **Desvantagens**:
  - Mais tabelas e joins.
  - Para dados verdadeiramente opacos (estado antes/depois da auditoria) é over-engineering.
- **Risco**: explosão de joins se aplicado a estruturas que nunca são consultadas por item.
- **Esforço**: same.

### Opção 2: Tudo em `JSONB`

- **Descrição**: cada PE/MU vira uma coluna `jsonb` no registro pai.
- **Vantagens**:
  - Menos tabelas; leitura do agregado inteiro em 1 query.
  - Schema flexível (bom para o par antes/depois da auditoria).
- **Desvantagens**:
  - Filtro/índice por item exige GIN e queries JSON — atrito com as regras que **filtram dependentes por vigência** e **descontos por tipo**.
  - Sem integridade referencial nem constraints por item.
- **Risco**: regras de negócio que hoje iteram itens ficam difíceis de expressar e testar.
- **Esforço**: lower (inicial), higher (quando precisar consultar por item).

### Opção 3: Híbrida por critério de acesso (RECOMENDADA)

- **Descrição**: decidir por estrutura, com base em **como o legado acessa o dado**:
  - **PE/MU consultado ou filtrado por item → tabela filha** (`@OneToMany`).
  - **MU/PE opaco, lido sempre junto com o pai e nunca filtrado → `JSONB`**.
- **Vantagens**:
  - Alinha o modelo ao comportamento real observado no Estágio 1.
  - Evita over/under-engineering; cada caso ganha a estrutura certa.
- **Desvantagens**:
  - Exige justificar caso a caso (este ADR já o faz).
- **Risco**: baixo — o critério é objetivo (filtra por item? sim→tabela / não→JSONB).
- **Esforço**: same.

## Decisão

**Adotamos a Opção 3 (híbrida por critério de acesso).** Regra: _se o legado filtra/itera o grupo por item, vira tabela filha; se o grupo é opaco e lido junto com o pai, vira JSONB._

Aplicação concreta:

| Estrutura legada                       | Tipo        | Acesso no legado                    | Mapeamento moderno                              |
| -------------------------------------- | ----------- | ----------------------------------- | ----------------------------------------------- |
| `BENEFICIARIO.GRP-DEPENDENTE`          | PE (máx 10) | filtra por vigência/CPF             | **Tabela `dependent`** (`@OneToMany`)           |
| Descontos do beneficiário              | PE          | filtra por tipo/vigência            | **Tabela `payment_deduction`** (`@OneToMany`)   |
| `PROGRAMA-SOCIAL` faixas por exercício | MU/PE       | indexado por exercício              | **Tabela `program_value_range`** (`@OneToMany`) |
| `AUDITORIA.CAMPO/VALOR-ANT/DEP`        | MU (máx 20) | lido junto, nunca filtrado por item | **`JSONB`** `changes` no `audit_event`          |

## Justificativa

O legado **itera e filtra** dependentes e descontos (vigência, tipo, duplicidade) — isso exige consulta por item, que tabela filha resolve com índice e o JSONB só resolve com atrito. Já o par antes/depois da auditoria é sempre lido junto com o evento e **nunca filtrado por campo individual** — JSONB é mais simples e ainda preserva flexibilidade de schema do registro imutável. A regra "filtra por item?" é objetiva e testável, evitando decisões ad hoc no Estágio 3.

## Consequências

### Positivas

- Modelo relacional fiel ao comportamento legado; regras de dependente/desconto viram queries e testes diretos.
- Auditoria simples e append-only sem proliferar tabelas para dados opacos.

### Negativas

- Mistura de estratégias exige que cada nova estrutura PE/MU passe pelo critério (mitigação: este ADR é a régua).
- JSONB da auditoria não tem constraint por campo (mitigação: validação na borda de escrita do contexto de Auditoria — ver ADR-003).

### Riscos

- Um grupo classificado como "opaco" hoje pode precisar de filtro amanhã (contingência: migração expand-contract movendo o JSONB para tabela filha, sem alterar a interface pública).

## Requisitos Relacionados

- Contextos: Gestão de Beneficiário e Auditoria ([bounded-contexts.md](../bounded-contexts.md)).
- Regras: CADD-1..4 (dependentes), DSCT-1..8 (descontos), RAUD-1 (auditoria).
- Mistério relacionado: MYS-006 (limite de dependentes 3 vs 5 — a constraint da tabela `dependent` dependerá dessa decisão de negócio).
