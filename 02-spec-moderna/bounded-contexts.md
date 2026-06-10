<!-- markdownlint-disable MD013 MD025 MD026 MD028 MD029 MD034 MD040 MD051 MD060 -->

# Mapa de Bounded Contexts — SIFAP 2.0

![ESTÁGIO 02 Spec Moderna](https://img.shields.io/badge/ESTÁGIO-02%20Spec%20Moderna-F25022?style=for-the-badge) ![TIPO Decisão](https://img.shields.io/badge/TIPO-Decisão-1A1A1A?style=for-the-badge) ![AGENTE @architect](https://img.shields.io/badge/AGENTE-@architect-737373?style=for-the-badge)

> Produzido por `/carve-bounded-contexts` a partir de [discovery-report.md](../01-arqueologia/discovery-report.md). Fundamentado nas 52 regras de [business-rules-catalog.md](../01-arqueologia/business-rules-catalog.md) e no [dependency-map.md](../01-arqueologia/dependency-map.md).
>
> ⚠️ **As decisões abaixo foram recomendações do `@architect`, ✅ ACEITAS pela equipe em 10/06/2026.** Os 4 bounded contexts finais estão confirmados; os mistérios bloqueadores de comportamento (não de fronteira) seguem para decisão antes das EARS.

## Princípio orientador

O SIFAP legado **não tem acoplamento por chamada** (zero `CALLNAT`). Todo acoplamento é **por DDM compartilhado**. Portanto, as fronteiras de contexto emergem da **propriedade dos dados (DDMs)**, não de cadeias de chamada. Os 4 DDMs são o ponto de partida: `BENEFICIARIO` (FNR 150), `PROGRAMA-SOCIAL` (151), `PAGAMENTO` (152), `AUDITORIA` (153).

Alvo: **Modular Monolith** — uma unidade implantável, módulos com fronteiras internas claras, comunicação **in-process**.

## Critérios de Avaliação

| Critério                  | Pergunta                                                                     | Sinal forte          |
| ------------------------- | ---------------------------------------------------------------------------- | -------------------- |
| **Coesão**                | As regras desse grupo servem à mesma capacidade de negócio?                  | Alta                 |
| **Acoplamento**           | Quantas dependências cruzam a fronteira (acesso a DDM de outro grupo)?       | Baixo                |
| **Frequência de mudança** | Os programas mudavam juntos (autor/data de alteração, proximidade de dados)? | Alta coesão temporal |

---

## Avaliação de Hipóteses

> As 5 hipóteses vêm da seção 7 do discovery-report.

### H1 · Cadastro de Beneficiário — **ACEITA**

- **Programas:** `CADBENEF`, `CADDEPEND`, `CADPROG`, `CONSBENF`
- **DDMs:** `BENEFICIARIO`, `PROGRAMA-SOCIAL`

| Critério      | Nota      | Evidência                                                                                                          |
| ------------- | --------- | ------------------------------------------------------------------------------------------------------------------ |
| Coesão        | **Alta**  | Regras CADB-1..5, CADD-1..4, CADP-1..3, CONS-1..2 — todas sobre identidade, dados cadastrais e elegibilidade-base. |
| Acoplamento   | **Médio** | Possui BENEFICIARIO e PROGRAMA-SOCIAL; só leitura cruzando para PAGAMENTO (histórico em CONSBENF).                 |
| Freq. mudança | **Alta**  | `CAD*` alterados pelos mesmos autores (Marcia Helena, José Ferreira) em janelas próximas.                          |

**Recomendação:** ACEITAR. Núcleo de identidade do sistema; entrada de todas as EARS.
**Decisão da equipe:** ✅ **ACEITA** (10/06/2026)

### H2 · Folha de Pagamento / Cálculo — **ACEITA (com ressalva crítica)**

- **Programas:** `CALCBENF`, `CALCCORR`, `CALCDSCT`, `BATCHPGT`
- **DDM:** `PAGAMENTO`

| Critério      | Nota      | Evidência                                                                                                   |
| ------------- | --------- | ----------------------------------------------------------------------------------------------------------- |
| Coesão        | **Alta**  | DSCT-1..8, BENF-1..12, CORR-1..5, BPGT-1..5 — cálculo financeiro do benefício.                              |
| Acoplamento   | **Médio** | Único cluster que **escreve** em PAGAMENTO; lê BENEFICIARIO/PROGRAMA-SOCIAL (anti-corruption layer com H1). |
| Freq. mudança | **Alta**  | Núcleo financeiro, alterações concentradas (Anderson Lima, Marcos Ferreira).                                |

> 🔴 **Ressalva (MYS-013/014):** `BATCHPGT` **reimplementa** `CALCBENF` e **não usa** `CALCDSCT`. Antes de fechar EARS, a equipe deve decidir se o contexto unifica o cálculo (uma fonte de verdade) ou preserva a duplicação legada. **Recomendação do architect:** unificar — `BATCHPGT` deve orquestrar o mesmo serviço de cálculo de `CALCBENF`/`CALCDSCT`.

**Recomendação:** ACEITAR como contexto único "Pagamento". Cálculo é o núcleo, não um contexto separado: as regras só existem para produzir um `PAGAMENTO`.
**Decisão da equipe:** ✅ **ACEITA** (10/06/2026) — contexto único "Pagamento". **Cálculo unificado** (resolve MYS-013/014): `BATCHPGT` passa a orquestrar o mesmo serviço de cálculo/desconto, eliminando a duplicação legada.

### H3 · Conciliação Financeira — **ACEITA**

- **Programa:** `BATCHCON`
- **Dados:** WORK FILE 1 (CNAB) + lê `PAGAMENTO`, escreve `AUDITORIA`

| Critério      | Nota      | Evidência                                                                                      |
| ------------- | --------- | ---------------------------------------------------------------------------------------------- |
| Coesão        | **Alta**  | BCON-1 — reconciliação com retorno bancário/SIAFI; capacidade distinta da geração de folha.    |
| Acoplamento   | **Baixo** | Fronteira clara com sistemas externos (bancos/SIAFI); toca PAGAMENTO só para atualizar status. |
| Freq. mudança | **Média** | Alterado por Patrícia Moura, isolado dos cálculos.                                             |

**Recomendação:** ACEITAR. Integração externa é uma fronteira natural (anti-corruption layer com bancos).
**Decisão da equipe:** ✅ **ACEITA** (10/06/2026)

### H4 · Auditoria — **ACEITA (como contexto + capacidade transversal)**

- **Programas:** `RELAUDIT` (+ `LOGAUDIT`, subprograma)
- **DDM:** `AUDITORIA`

| Critério      | Nota                  | Evidência                                                                                  |
| ------------- | --------------------- | ------------------------------------------------------------------------------------------ |
| Coesão        | **Alta**              | RAUD-1..2; trilha imutável com obrigação legal própria (IN-TCU 63/2010, retenção 10 anos). |
| Acoplamento   | **Alto (de entrada)** | `LOGAUDIT` é chamado por quase todos os programas → escrita transversal.                   |
| Freq. mudança | **Baixa**             | Estável; raramente alterado.                                                               |

> **Tensão resolvida:** o alto acoplamento de _entrada_ não invalida a fronteira — indica que AUDITORIA deve expor uma **interface de escrita** (`recordAuditEvent`) consumida pelos demais contextos via domain event. A _propriedade_ do dado e as regras de retenção/exibição são exclusivas deste contexto.
> 🔴 **MYS-015:** `RELAUDIT` esconde ações `EX`. A spec moderna deve **não** herdar esse filtro (compliance).

**Recomendação:** ACEITAR como contexto próprio, com capacidade de escrita transversal via evento.
**Decisão da equipe:** ✅ **ACEITA** (10/06/2026) — contexto próprio com escrita transversal via domain event.

### H5 · Relatórios & Elegibilidade — **REJEITADA (dividida)**

- **Programas originais:** `BATCHREL`, `RELPGT`, `VALELEG`, `VALBENEF`, `VALDOCS`

| Critério      | Nota           | Evidência                                                                                                            |
| ------------- | -------------- | -------------------------------------------------------------------------------------------------------------------- |
| Coesão        | **Baixa**      | Mistura duas capacidades distintas: **relatório** (leitura/saída) e **validação/elegibilidade** (regra de admissão). |
| Acoplamento   | **Misto**      | Relatórios leem PAGAMENTO/BENEFICIARIO; validações pertencem ao domínio de Cadastro.                                 |
| Freq. mudança | **Divergente** | `VAL*` mudam com regras de cadastro; `REL*` mudam com formato de saída.                                              |

**Recomendação:** REJEITAR o agrupamento. Redistribuir:

- `VALELEG`, `VALBENEF`, `VALDOCS` → **H1 (Cadastro)** — são regras de admissão do beneficiário (VELE-1..5, VALB-1..2, VALD-1..2).
- `RELPGT`, `BATCHREL` → **H2 (Pagamento)** como capacidade de leitura/relatório; `RELAUDIT` já está em H4.

> Baixa coesão é o sinal clássico de fronteira mal posicionada (Passo 2 do critério). Relatório não é um domínio — é uma projeção dos contextos donos dos dados.

**Decisão da equipe:** ✅ **ACEITA a divisão** (10/06/2026) — validações → Beneficiário; relatórios → Pagamento/Auditoria.

---

## Bounded Contexts Finais

### 1. Gestão de Beneficiário (Beneficiary Management)

- **Responsabilidade:** Possui a identidade e o ciclo de vida cadastral do beneficiário e seus dependentes, o catálogo de programas sociais e as regras de elegibilidade/validação que admitem (ou não) um beneficiário em um programa. É a porta de entrada de todo o sistema.
- **Dados próprios:** `BENEFICIARIO` (FNR 150), `PROGRAMA-SOCIAL` (FNR 151) → tabelas `beneficiary`, `dependent`, `social_program`.
- **Interface pública:**
  - `findBeneficiary(cpf | nis) : BeneficiaryView`
  - `checkEligibility(cpf, programCode) : EligibilityResult`
  - `getProgramParameters(programCode) : ProgramView`
- **Por que é contexto próprio:** alta coesão (identidade + elegibilidade) e propriedade exclusiva de BENEFICIARIO/PROGRAMA-SOCIAL.

### 2. Processamento de Pagamento (Payment Processing)

- **Responsabilidade:** Calcula o valor do benefício (fatores regional/familiar/renda/idade, 13º, abono), aplica descontos (teto 30%, judicial sem teto, contribuição), gera a folha mensal e mantém o histórico de pagamentos e correções monetárias. **Única fonte de verdade do cálculo** (resolve a duplicação BATCHPGT/CALCBENF).
- **Dados próprios:** `PAGAMENTO` (FNR 152) → tabelas `payment`, `payment_deduction`, `payment_correction`.
- **Interface pública:**
  - `calculateBenefit(cpf, competence) : Payment`
  - `runMonthlyPayroll(competence) : PayrollResult`
  - `applyDeductions(paymentId) : Payment`
  - `applyRetroactiveCorrection(cpf, period) : CorrectionResult`
  - `getPaymentHistory(cpf) : List<PaymentView>`
- **Por que é contexto próprio:** único cluster que escreve em PAGAMENTO; núcleo financeiro de alta coesão.

### 3. Conciliação Bancária (Bank Reconciliation)

- **Responsabilidade:** Recebe arquivos de retorno CNAB dos bancos (BB/CAIXA) e do SIAFI, concilia com os pagamentos gerados, marca confirmações/rejeições e registra divergências. Anti-corruption layer com os sistemas financeiros externos.
- **Dados próprios:** arquivos de retorno (staging CNAB); **não possui** DDM — atua sobre `PAGAMENTO` (status) via interface do contexto de Pagamento.
- **Interface pública:**
  - `importReturnFile(file) : ImportResult`
  - `reconcile(competence) : ReconciliationReport`
- **Por que é contexto próprio:** baixo acoplamento e fronteira natural com sistemas externos.

### 4. Auditoria & Conformidade (Audit & Compliance)

- **Responsabilidade:** Registra de forma imutável toda ação relevante do sistema (inclusão, alteração, exclusão, batch, divergência) e fornece consulta/relatório da trilha, respeitando a retenção legal (IN-TCU 63/2010). Exibição **completa**, sem ocultar exclusões.
- **Dados próprios:** `AUDITORIA` (FNR 153) → tabela `audit_event` (append-only).
- **Interface pública:**
  - `recordAuditEvent(event)` ← consumido por todos os contextos (via domain event)
  - `queryAuditTrail(filters) : List<AuditEvent>`
- **Por que é contexto próprio:** dado e regras de retenção exclusivos; obrigação legal autônoma.

---

## Comunicação Inter-Context

> Modular Monolith — comunicação **in-process** (interface ou domain event), nunca HTTP entre serviços.

| De → Para                | Direção           | Mecanismo                                                                            | Dados trocados                                                                       |
| ------------------------ | ----------------- | ------------------------------------------------------------------------------------ | ------------------------------------------------------------------------------------ |
| Pagamento → Beneficiário | Pagamento chama   | Interface in-process (`findBeneficiary`, `getProgramParameters`, `checkEligibility`) | IDs + DTOs de leitura (anti-corruption layer; Pagamento não escreve em BENEFICIARIO) |
| Conciliação → Pagamento  | Conciliação chama | Interface in-process (atualiza status do pagamento)                                  | paymentId + status de retorno                                                        |
| Todos → Auditoria        | Unidirecional     | **Domain event** (`AuditEventRecorded`)                                              | quem/quando/ação/entidade/antes-depois                                               |
| Beneficiário → Pagamento | Evento (opcional) | Domain event (`BeneficiaryStatusChanged`)                                            | cpf + novo status (para reprocessar elegibilidade)                                   |

Regras:

- Beneficiário é **fonte de verdade** de cadastro; Pagamento só **lê** (sem escrita cruzada).
- Auditoria é **somente escrita** a partir dos outros contextos (via evento) e **somente leitura** para relatórios.
- Nenhum contexto é ilha: todos têm ao menos um caminho de comunicação definido.

## Diagrama Mermaid do Mapa de Contexto

```mermaid
flowchart TD
  BEN["Gestão de Beneficiário<br/>(BENEFICIARIO, PROGRAMA-SOCIAL)"]
  PAG["Processamento de Pagamento<br/>(PAGAMENTO)"]
  CON["Conciliação Bancária<br/>(CNAB / SIAFI)"]
  AUD["Auditoria & Conformidade<br/>(AUDITORIA)"]
  EXT(["Sistemas Externos<br/>BB · CAIXA · SIAFI"])

  PAG -->|"lê: findBeneficiary,<br/>checkEligibility, getProgram"| BEN
  CON -->|"atualiza status"| PAG
  EXT -->|"arquivo retorno CNAB"| CON
  BEN -.->|"evento: BeneficiaryStatusChanged"| PAG
  BEN -.->|"evento: AuditEventRecorded"| AUD
  PAG -.->|"evento: AuditEventRecorded"| AUD
  CON -.->|"evento: AuditEventRecorded"| AUD

  classDef ctx fill:#0f172a,stroke:#334155,color:#e2e8f0;
  classDef ext fill:#1e293b,stroke:#334155,color:#e2e8f0;
  class BEN,PAG,CON,AUD ctx;
  class EXT ext;
```

---

## Pendências antes das EARS (gate)

Estes mistérios bloqueadores afetam diretamente as fronteiras/comportamento e precisam de decisão da equipe/facilitador:

- **MYS-013/014** — unificar cálculo/desconto no contexto de Pagamento (recomendado) vs preservar duplicação legada.
- **MYS-015** — Auditoria não deve herdar o filtro de exclusões (`EX`).
- **MYS-001/004** — fórmula do benefício, teto de descontos, IPCA e contribuição: confirmar regra canônica antes de virar EARS.
- **MYS-016** — status `'S'` automático para idosos >75: definir se Beneficiário mantém esse comportamento.

---

## Próximos passos

1. ✅ Equipe confirmou as 4 fronteiras e o cálculo unificado (10/06/2026).
2. `/generate-adr` para: (a) estratégia de mapeamento Adabas→JPA (MU/PE), (b) fronteira de Pagamento com cálculo unificado, (c) Auditoria via domain event.
3. `/write-ears-spec` traduzindo as regras confirmadas em `SPECIFICATION.md` com `source_legacy:`.
4. `/design-modular-monolith` com C4 L1–L2 e esqueleto OpenAPI.
