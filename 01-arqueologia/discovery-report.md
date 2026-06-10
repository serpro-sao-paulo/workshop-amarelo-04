<!-- markdownlint-disable MD013 MD025 MD026 MD028 MD029 MD034 MD040 MD051 MD060 -->

# Relatório de Descoberta — Estágio 1: Arqueologia Digital

![ESTÁGIO 01 Arqueologia](https://img.shields.io/badge/ESTÁGIO-01%20Arqueologia-F25022?style=for-the-badge) ![TIPO Worksheet](https://img.shields.io/badge/TIPO-Worksheet-1A1A1A?style=for-the-badge) ![PREENCHA Durante S1](https://img.shields.io/badge/PREENCHA-Durante%20S1-737373?style=for-the-badge)

> 🗺 **Você está aqui:** [Kit PT-BR](../README.md) → [Estágio 1](README.md) → **discovery-report**

> **Para quem é isto?** Este é um **artefato preenchido pelo time** durante o Estágio 1 (Arqueologia).
>
> **O que você terá ao final do estágio:**
>
> 1. Este documento totalmente preenchido com os dados reais do legado SIFAP
> 2. Rastreabilidade para `01-arqueologia/legado-sifap/` (programas `.NSN` e DDMs)
> 3. Base de evidência usada nas EARS do Estágio 2 (`source_legacy:`)
>
> 📘 **Guia passo a passo:** [`GUIDE.md`](GUIDE.md).

> Este documento consolida todas as descobertas do Estágio 1.
> Preencha cada seção com as conclusões do time. **Este é o input principal do Estágio 2** — sem ele, a especificação vira chute.

**Time**: [Nome do Time]
**Data**: 10/06/2026
**Edição**:
**Participantes**: [Liste os membros e suas personas]

> ⚠️ **Cobertura desta passada:** inventário, mapa de dependências e DDMs cobrem os **15/15 programas** e **4/4 DDMs**. A extração de regras e o catálogo de mistérios também cobrem agora os **15/15 programas**. **Confiança geral: Média-Alta** (núcleo financeiro lido; restam 7 mistérios bloqueadores a decidir com facilitador).

---

## 1. Sumário Executivo

O SIFAP é um sistema de missão crítica de pagamento de benefícios sociais (Natural/Adabas, 29 anos), composto de **15 programas `.NSN`** e **4 DDMs** ([inventory.md](inventory.md)). Os programas **não se chamam entre si** — não há `CALLNAT`/`INCLUDE`; o acoplamento é **inteiramente por DDMs compartilhados**, com `PAGAMENTO` e `BENEFICIARIO` como hubs ([dependency-map.md](dependency-map.md)). Nesta passada foram extraídas **25 regras de negócio** do núcleo de Cálculo, das quais **5 confirmadas** contra a doc de 2012 e o restante inferido do código ([business-rules-catalog.md](business-rules-catalog.md)). O maior risco é **MYS-001**: a fórmula real do benefício é multiplicativa (5 fatores), mas a documentação registra fórmula aditiva — divergência que afeta o valor de todo benefício ([mysteries-found.md](mysteries-found.md)). A confiança para modernização é **Média**: a base de dados e o fluxo estão claros, mas 12 programas ainda não foram lidos em profundidade e há 4 mistérios bloqueadores no núcleo financeiro.

---

## 2. Visão Geral do Sistema

### 2.1 Propósito do SIFAP

Gestão, cálculo, fiscalização e pagamento de benefícios sociais federais: cadastro de beneficiários, cálculo da folha mensal, aplicação de descontos/correções, conciliação bancária (CNAB/SIAFI) e trilha de auditoria ([legado-sifap/README.md](legado-sifap/README.md)).

### 2.2 Arquitetura Legada

- **15 programas Natural**: 4 online (cadastro/consulta), 3 batch, 3 cálculo, 3 validação, 2 relatório ([inventory.md](inventory.md)).
- **4 DDMs Adabas**: `BENEFICIARIO` (FNR 150), `PROGRAMA-SOCIAL` (151), `PAGAMENTO` (152), `AUDITORIA` (153).
- **Acoplamento por dados, não por chamada** — 0 arestas programa-a-programa; 22 arestas programa-a-dados ([dependency-map.md](dependency-map.md)).
- **Entrada externa**: `BATCHCON` lê WORK FILE 1 (retorno CNAB), fora da base Adabas.

### 2.3 Usuários e Perfis

Operadores CGPB/DEFIS via terminal 3270 (transações `SFnn`); jobs batch agendados (JES2). Perfis citados na doc: ADM/OPR/CON/AUD/SUP; alteração de CPF exige nível SUPERVISOR (RN-009).

---

## 3. Principais Descobertas

### 3.1 Regras de Negócio Críticas

> Confirmadas contra `legacy-docs/REGRAS-NEGOCIO-2012.md`. Ver [business-rules-catalog.md](business-rules-catalog.md).

1. **DSCT-1** — Descontos não judiciais limitados a 30% do bruto; judiciais (`J`) sem teto. `EARS: Unwanted`. [CALCDSCT.NSN#L165](legado-sifap/natural-programs/CALCDSCT.NSN#L165) (RN-021). 🔴
2. **BENF-5** — Fator de renda por faixa (≤300=1,0 … >1500=0,40), primeira faixa cujo teto ≥ renda. `EARS: State-driven`. [CALCBENF.NSN#L120](legado-sifap/natural-programs/CALCBENF.NSN#L120) (RN-018). 🟠
3. **BENF-2** — Cálculo só para beneficiário com `STATUS='A'`. `EARS: Unwanted`. [CALCBENF.NSN#L160](legado-sifap/natural-programs/CALCBENF.NSN#L160). 🟠
4. **BENF-11 / DSCT-6** — Todos os valores são truncados (não arredondados) a 2 casas. `EARS: Ubiquitous`. [CALCBENF.NSN#L232](legado-sifap/natural-programs/CALCBENF.NSN#L232) (RN-014). 🟡
5. **DSCT-2** — Contribuição social obrigatória progressiva por faixa (3/5/7/9%). `EARS: Ubiquitous`. [CALCDSCT.NSN#L58](legado-sifap/natural-programs/CALCDSCT.NSN#L58) (RN-022, alíquotas a confirmar). 🔴

### 3.2 Dependências Complexas

Não há cascata por chamada (sem CALLNAT). O risco está na **contenção de dados em `PAGAMENTO`**: escrito por `CALCBENF`/`BATCHPGT` (STORE) e alterado por `CALCCORR`/`CALCDSCT`/`BATCHCON` (UPDATE) — a **ordem de execução** entre eles é crítica e não documentada ([dependency-map.md](dependency-map.md)). `PAGAMENTO` e `BENEFICIARIO` são acessados por 8 programas cada.

### 3.3 Dívida Técnica Identificada

- [ ] Lógica de negócio duplicada/divergente: desconto de 3% em `CALCBENF` vs cálculo completo em `CALCDSCT` (MYS-007).
- [ ] Tabela IPCA desatualizada (só 2010–2012) com falha silenciosa (MYS-003).
- [ ] Código morto não removido (bloco "Plano Verão", MYS-011).
- [ ] Programas órfãos: `VALBENEF`, `VALDOCS` sem chamadores e sem acesso a DDM.

### 3.4 Gaps de Documentação

A doc de 2012 cobre ~25% das regras e está marcada como incompleta. Não cobre: 13º/abono natalino, "FATOR-K", pro rata, exceção judicial, bypass região 99, conciliação (BATCHCON), integração CadÚnico. Os programas de cálculo nunca tiveram documentação técnica.

---

## 4. Mistérios e Riscos

### 4.1 Mistérios Não Resolvidos

> Bloqueadores primeiro. Catálogo completo (12) em [mysteries-found.md](mysteries-found.md).

| ID          | Descrição                                                                           | Risco para Migração                                                   |
| ----------- | ----------------------------------------------------------------------------------- | --------------------------------------------------------------------- |
| **MYS-001** | Fórmula do benefício multiplicativa (código) vs aditiva (doc RN-013) — o "FATOR-K". | 🔴 Bloqueador. Valor de todo benefício errado se a EARS seguir a doc. |
| **MYS-002** | Teto de 30% trunca no laço e não gera auditoria (diverge de RN-021).                | 🔴 Bloqueador. Valor de desconto e trilha divergentes.                |
| **MYS-003** | Tabela IPCA só 2010–2012; correções 2013+ retornam zero silencioso.                 | 🔴 Bloqueador. Correção retroativa incorreta.                         |
| **MYS-004** | Contribuição social escapa do teto; alíquotas divergentes; tipo `C` não tratado.    | 🔴 Bloqueador. Total de desconto incorreto.                           |
| MYS-005     | Bypass de elegibilidade por região 99.                                              | 🟠 Burla de validação. Investigar `VALELEG.NSN`.                      |
| MYS-006     | Limite de dependentes 3 (doc) vs >4 (código).                                       | 🟠 Benefício inflado.                                                 |
| MYS-007     | Desconto duplicado CALCBENF × CALCDSCT.                                             | 🟠 Pagamento pode gravar desconto errado.                             |

### 4.2 Riscos para o Estágio 2

1. **Não use a doc de 2012 como fonte de verdade para cálculo** — o código diverge (MYS-001/002/004). O `.NSN` é a fonte autoritativa.
2. **12 de 15 programas ainda sem extração de regras** — a especificação de cadastro, batch, validação e relatórios está incompleta.
3. **Ordem de execução no `PAGAMENTO`** precisa ser definida explicitamente (quem grava, quem atualiza, em que sequência).

---

## 5. Recomendações

### 5.1 O que migrar primeiro

| Prioridade | Funcionalidade                                         | Justificativa                                                   |
| ---------- | ------------------------------------------------------ | --------------------------------------------------------------- |
| 1          | Cálculo do benefício (CALCBENF)                        | Núcleo financeiro; resolve MYS-001 (FATOR-K) que bloqueia tudo. |
| 2          | Cálculo de descontos (CALCDSCT)                        | Regra crítica de teto 30%/judicial; resolve MYS-002/004.        |
| 3          | Cadastro de beneficiário (CADBENEF + DDM BENEFICIARIO) | Entidade-raiz de todas as EARS.                                 |

### 5.2 O que descartar

- Bloco "Plano Verão" (CALCCORR, código morto 1989–91): não reimplementar.
- Tabela IPCA hardcoded: substituir por fonte de dados externa, não migrar o array fixo.

### 5.3 O que evoluir

- Auditoria: hoje `RELAUDIT` filtra ações `EX` na exibição — modernizar para trilha imutável e completa.
- Correção monetária: externalizar índices em vez de tabela embutida.
- Validações órfãs (`VALBENEF`/`VALDOCS`): transformar em serviços de validação efetivamente chamados.

---

## 6. Métricas do Estágio

| Métrica                             | Valor                                   |
| ----------------------------------- | --------------------------------------- |
| Programas analisados (profundidade) | 15 / 15                                 |
| Programas mapeados (dependências)   | 15 / 15                                 |
| DDMs mapeados                       | 4 / 4                                   |
| Regras de negócio encontradas       | 52                                      |
| Regras escondidas encontradas       | ~10 / 10                                |
| Easter eggs encontrados             | 2 / 3 (região 99, prefixos doc 000/999) |
| Termos no glossário                 | 38                                      |
| Mistérios catalogados               | 18                                      |
| Tempo total gasto                   | \_\_\_ horas                            |

---

## 7. Notas para o Próximo Estágio

**Hipóteses de Recorte (Bounded Contexts) — para o `@architect-agent` avaliar, NÃO são decisões:**

1. **Cadastro de Beneficiário** — `CADBENEF`, `CADDEPEND`, `CADPROG`, `CONSBENF` · DDMs `BENEFICIARIO`, `PROGRAMA-SOCIAL`. _Racional: cluster que possui os dados cadastrais; entrada de todo o resto._
2. **Folha de Pagamento / Cálculo** — `CALCBENF`, `CALCCORR`, `CALCDSCT`, `BATCHPGT` · DDM `PAGAMENTO`. _Racional: único cluster que escreve em PAGAMENTO; núcleo financeiro._
3. **Conciliação Financeira** — `BATCHCON` · WORK FILE CNAB + DDMs `PAGAMENTO`, `AUDITORIA`. _Racional: fronteira com sistemas externos (bancos/SIAFI)._
4. **Auditoria** — `RELAUDIT` (e `LOGAUDIT`) · DDM `AUDITORIA`. _Racional: trilha imutável com obrigação legal própria (IN-TCU 63/2010)._
5. **Relatórios & Elegibilidade** — `BATCHREL`, `RELPGT`, `VALELEG`, `VALBENEF`, `VALDOCS`. _Racional: leitura/derivação sem escrita; candidatos a serviços de consulta e validação._

**Antes de escrever EARS:** resolver os 7 mistérios bloqueadores (MYS-001 a MYS-004, MYS-013 a MYS-016) com o facilitador/gestor. A extração dos 15 programas está completa.

---

## Definição de Pronto deste relatório

- [ ] Todas as seções acima preenchidas (sem placeholders).
- [ ] Pelo menos 5 regras críticas listadas em §3.1, cada uma referenciando uma `BR-XXX` do catálogo.
- [ ] Decisões de migrar/descartar/evoluir em §5 cobrem as 8+ funcionalidades principais.
- [ ] Métricas de §6 conferem com os outros artefatos (glossary.md, business-rules-catalog.md, mysteries-found.md).

— Paula

---

### Continuar a leitura

<table width="100%">
<tr>
<td width="50%" valign="top" align="left">
<sub><strong>← ANTERIOR</strong></sub><br/>
<a href="mysteries-found.md"><strong>mysteries-found.md</strong></a><br/>
<sub>Lista de mistérios.</sub>
</td>
<td width="50%" valign="top" align="right">
<sub><strong>PRÓXIMO →</strong></sub><br/>
<a href="../02-spec-moderna/GUIDE.md"><strong>Estágio 2 — Spec</strong></a><br/>
<sub>Próximo estágio: spec moderna.</sub>
</td>
</tr>
</table>

<sub>↑ <a href="../README.md">Voltar ao Kit PT-BR</a></sub>
