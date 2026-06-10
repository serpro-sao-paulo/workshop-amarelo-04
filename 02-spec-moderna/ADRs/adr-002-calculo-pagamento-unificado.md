<!-- markdownlint-disable MD013 MD025 MD026 MD028 MD029 MD034 MD040 MD051 MD060 -->

# ADR-002: Cálculo de pagamento unificado (eliminar a duplicação BATCHPGT/CALCBENF)

**Data**: 2026-06-10
**Status**: Aceita
**Decisores**: @architect + equipe (Estágio 2)

## Contexto

O Estágio 1 revelou que a folha mensal de produção **não compartilha** a lógica de cálculo:

- `CALCBENF` calcula o benefício individual ([CALCBENF.NSN#L225](../../01-arqueologia/legado-sifap/natural-programs/CALCBENF.NSN#L225)) e `CALCDSCT` calcula os descontos completos com teto de 30%, exceção judicial e contribuição ([CALCDSCT.NSN#L165](../../01-arqueologia/legado-sifap/natural-programs/CALCDSCT.NSN#L165)).
- Mas `BATCHPGT` (a folha real) **reimplementa** o cálculo do benefício ([BATCHPGT.NSN#L240](../../01-arqueologia/legado-sifap/natural-programs/BATCHPGT.NSN#L240)) e aplica **só um desconto simplificado de 3%**, **sem chamar CALCDSCT** ([BATCHPGT.NSN#L307](../../01-arqueologia/legado-sifap/natural-programs/BATCHPGT.NSN#L307)).

Consequência: existem **duas fontes de verdade** para o cálculo (MYS-013) e a produção **ignora** as regras de desconto reais (MYS-014). Não havia `CALLNAT` no legado — a duplicação é estrutural. O contexto de Pagamento foi aceito como único ([bounded-contexts.md](bounded-contexts.md), H2); falta decidir **como** consolidar o cálculo na modernização.

## Opções Consideradas

### Opção 1: Preservar a duplicação legada (paridade comportamental estrita)

- **Descrição**: replicar fielmente os dois caminhos — folha usa 3% simplificado; cálculo avulso usa CALCDSCT completo.
- **Vantagens**:
  - Paridade byte-a-byte com a produção atual; testes de equivalência passam sem discussão de negócio.
- **Desvantagens**:
  - Perpetua um provável **bug de 29 anos** (folha sem descontos reais) no sistema novo.
  - Duas implementações de cálculo para manter e testar.
- **Risco**: institucionaliza divergência financeira; auditoria futura questiona por que a folha ignora descontos legais.
- **Esforço**: higher (mantém dois caminhos).

### Opção 2: Cálculo unificado — um único serviço de domínio (RECOMENDADA)

- **Descrição**: um `BenefitCalculationService` + `DeductionService` no contexto de Pagamento. Tanto o cálculo avulso quanto `runMonthlyPayroll` (sucessor de BATCHPGT) **chamam o mesmo serviço**. A folha passa a aplicar os descontos completos (CALCDSCT).
- **Vantagens**:
  - Uma fonte de verdade; elimina MYS-013/014.
  - A folha mensal passa a aplicar teto 30%/judicial/contribuição corretamente.
- **Desvantagens**:
  - **Muda o comportamento financeiro** da folha — valores líquidos podem diferir do legado; exige sign-off de negócio e provável backfill/explicação.
- **Risco**: diferença de valores na primeira folha pós-migração (contingência: rodar em paralelo/shadow e reconciliar antes do corte).
- **Esforço**: same (uma implementação só, mas com validação de negócio).

### Opção 3: Unificar o cálculo do benefício, manter desconto da folha como está

- **Descrição**: compartilhar só o cálculo do benefício; folha continua com 3% simplificado.
- **Vantagens**: remove metade da duplicação (MYS-013) com menor impacto financeiro.
- **Desvantagens**: mantém MYS-014 (folha ainda sem descontos reais) — meio-termo incoerente.
- **Risco**: confusão sobre qual desconto é "o certo".
- **Esforço**: same.

## Decisão

**Adotamos a Opção 2 (cálculo unificado).** O contexto de Pagamento expõe um único serviço de cálculo de benefício e um único de descontos; `runMonthlyPayroll` e o cálculo avulso o consomem. A migração segue **Strangler Fig**: o serviço novo roda em **modo shadow** contra a folha legada, os resultados são reconciliados, e só então o caminho legado é desativado.

## Justificativa

Preservar a duplicação (Opção 1) congelaria um defeito conhecido — a folha que paga ~3,8M de benefícios/mês **deixa de aplicar os descontos legais**. Como o objetivo da modernização é o sistema, não o defeito, unificamos. O risco real (valores diferentes na 1ª folha) é gerenciável com execução shadow + reconciliação, e a decisão final de negócio sobre os números fica registrada nos mistérios MYS-002/004/014. A Opção 3 é um meio-termo incoerente que mantém o pior dos dois mundos.

## Consequências

### Positivas

- Uma única implementação testável do cálculo; testes de equivalência focam em `CALCBENF`+`CALCDSCT` como referência (não no BATCHPGT defeituoso).
- A folha passa a respeitar teto de 30%, desconto judicial e contribuição.

### Negativas

- Valores líquidos da folha podem mudar vs legado (mitigação: shadow run + reconciliação + sign-off de negócio antes do corte).
- Requer resolver MYS-002/004 (regra canônica de desconto) antes de finalizar as EARS.

### Riscos

- Resistência de negócio à mudança de valores (contingência: apresentar a diferença como correção de conformidade, com trilha de auditoria).

## Requisitos Relacionados

- Contexto: Processamento de Pagamento ([bounded-contexts.md](bounded-contexts.md), H2).
- Regras: BENF-1..12, DSCT-1..8, BPGT-1..5.
- Mistérios: **MYS-013, MYS-014** (resolvidos por esta decisão de design); **MYS-002, MYS-004** (regra de negócio a confirmar antes das EARS).
- Padrão: Strangler Fig (coexistência legado/moderno).
