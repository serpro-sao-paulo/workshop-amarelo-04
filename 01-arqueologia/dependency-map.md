<!-- markdownlint-disable MD013 MD025 MD026 MD028 MD029 MD034 MD040 MD051 MD060 -->

# Mapa de Dependências — SIFAP Legado

![ESTÁGIO 01 Arqueologia](https://img.shields.io/badge/ESTÁGIO-01%20Arqueologia-F25022?style=for-the-badge) ![TIPO Worksheet](https://img.shields.io/badge/TIPO-Worksheet-1A1A1A?style=for-the-badge) ![PREENCHA Durante S1](https://img.shields.io/badge/PREENCHA-Durante%20S1-737373?style=for-the-badge)

> 🗺 **Você está aqui:** [Kit PT-BR](../README.md) → [Estágio 1](README.md) → **dependency-map**

> **Para quem é isto?** Este é um **artefato preenchido pelo time** durante o Estágio 1 (Arqueologia).
>
> **O que você terá ao final do estágio:**
>
> 1. Este documento totalmente preenchido com os dados reais do legado SIFAP
> 2. Rastreabilidade para `01-arqueologia/legado-sifap/` (programas `.NSN` e DDMs)
> 3. Base de evidência usada nas EARS do Estágio 2 (`source_legacy:`)
>
> 📘 **Guia passo a passo:** [`GUIDE.md`](GUIDE.md).

> Use diagramas Mermaid para mapear as dependências entre programas Natural e DDMs Adabas.
> O objetivo é visualizar "quem chama quem" e "quem lê/escreve o quê".

## Como descobrir dependências

- Use `grep` ou Copilot Chat para listar todas as ocorrências de `CALLNAT` nos 15 arquivos `.NSN`.
- Prompt útil: _"Liste todas as ocorrências de CALLNAT nestes arquivos e desenhe um diagrama Mermaid."_
- Para leitura/escrita em DDMs: procure por `READ`, `READ LOGICAL`, `STORE`, `UPDATE`, `DELETE`.

## Diagrama de Dependências entre Programas

> **Escopo:** `01-arqueologia/legado-sifap/natural-programs/` (15 programas, recursivo).
> **Descoberta-chave:** **não há nenhum `CALLNAT` nem `INCLUDE`** em nenhum dos 15 programas. Os programas **não chamam uns aos outros** — toda reutilização é via `PERFORM` (sub-rotinas internas). Portanto o acoplamento do SIFAP é **por dados** (DDMs compartilhados), não por chamada de programa. Cada programa é um ponto de entrada independente (online ou batch).

```mermaid
flowchart LR
 %% NAO HA arestas CALLNAT/INCLUDE entre programas - acoplamento e so por DDM compartilhado

 subgraph Online["Online (3270)"]
 CADBENEF["CADBENEF.NSN"]
 CADDEPEND["CADDEPEND.NSN"]
 CADPROG["CADPROG.NSN"]
 CONSBENF["CONSBENF.NSN"]
 end

 subgraph Calc["Cálculo"]
 CALCBENF["CALCBENF.NSN"]
 CALCCORR["CALCCORR.NSN"]
 CALCDSCT["CALCDSCT.NSN"]
 end

 subgraph Batch["Batch"]
 BATCHPGT["BATCHPGT.NSN"]
 BATCHCON["BATCHCON.NSN"]
 BATCHREL["BATCHREL.NSN"]
 end

 subgraph Rel["Relatórios"]
 RELPGT["RELPGT.NSN"]
 RELAUDIT["RELAUDIT.NSN"]
 end

 subgraph Val["Validação (órfãos: sem DDM e sem chamadores)"]
 VALELEG["VALELEG.NSN"]
 VALBENEF["VALBENEF.NSN"]
 VALDOCS["VALDOCS.NSN"]
 end

 DDM_BEN[("BENEFICIARIO")]
 DDM_PG[("PAGAMENTO")]
 DDM_PS[("PROGRAMA-SOCIAL")]
 DDM_AU[("AUDITORIA")]
 WORK[/"WORK FILE 1<br/>(CNAB retorno)"/]

 %% Escritas (STORE/UPDATE) - seta cheia
 CADBENEF -->|STORE/UPDATE| DDM_BEN
 CADDEPEND -->|UPDATE| DDM_BEN
 CADPROG -->|STORE| DDM_PS
 CALCBENF -->|STORE| DDM_PG
 CALCCORR -->|UPDATE| DDM_PG
 CALCDSCT -->|UPDATE| DDM_PG
 BATCHPGT -->|STORE| DDM_PG
 BATCHCON -->|UPDATE| DDM_PG
 BATCHCON -->|STORE| DDM_AU

 %% Leituras (READ/FIND) - seta tracejada
 CONSBENF -.READ/FIND.-> DDM_BEN
 CONSBENF -.READ.-> DDM_PG
 CADBENEF -.FIND.-> DDM_BEN
 CADDEPEND -.FIND.-> DDM_BEN
 CADPROG -.FIND.-> DDM_PS
 CALCBENF -.FIND.-> DDM_BEN
 CALCBENF -.FIND.-> DDM_PS
 CALCCORR -.READ.-> DDM_PG
 CALCDSCT -.FIND.-> DDM_PG
 CALCDSCT -.FIND.-> DDM_BEN
 BATCHPGT -.READ/FIND.-> DDM_BEN
 BATCHPGT -.READ/FIND.-> DDM_PG
 BATCHPGT -.FIND.-> DDM_PS
 BATCHCON -.READ/FIND.-> DDM_PG
 BATCHCON -.READ.-> DDM_AU
 BATCHCON -.READ.-> WORK
 BATCHREL -.READ.-> DDM_PG
 BATCHREL -.FIND.-> DDM_BEN
 RELPGT -.READ.-> DDM_PG
 RELPGT -.FIND.-> DDM_BEN
 RELAUDIT -.READ.-> DDM_AU
 VALELEG -.FIND.-> DDM_BEN
 VALELEG -.FIND.-> DDM_PS

 classDef ddm fill:#0f172a,stroke:#334155,color:#e2e8f0;
 classDef prog fill:#0f172a,stroke:#334155,color:#e2e8f0;
 class DDM_BEN,DDM_PG,DDM_PS,DDM_AU ddm;
 class CADBENEF,CADDEPEND,CADPROG,CONSBENF,CALCBENF,CALCCORR,CALCDSCT,BATCHPGT,BATCHCON,BATCHREL,RELPGT,RELAUDIT,VALELEG,VALBENEF,VALDOCS prog;
```

> Cobertura: **15/15 programas** e **4/4 DDMs** (+ WORK FILE 1, externo). `VALBENEF` e `VALDOCS` aparecem sem nenhuma aresta de dados — ver órfãos abaixo.

## Diagrama de Fluxo de Dados (DDMs)

```mermaid
flowchart LR
 subgraph "Entrada de Dados"
 UI["Terminal 3270"]
 BATCH["Arquivos Batch"]
 end

 subgraph "Processamento"
 PROG["Programas Natural"]
 end

 subgraph "Armazenamento (Adabas)"
 DDM1[("BENEFICIARIO")]
 DDM2[("PAGAMENTO")]
 DDM3[("PROGRAMA-SOCIAL")]
 DDM4[("AUDITORIA")]
 end

 UI --> PROG
 BATCH --> PROG
 PROG <--> DDM1
 PROG <--> DDM2
 PROG <--> DDM3
 PROG <--> DDM4
```

> Os 4 DDMs reais encontrados em [`../01-arqueologia/legado-sifap/adabas-ddms/`](../01-arqueologia/legado-sifap/adabas-ddms/): `BENEFICIARIO` (FNR 150), `PROGRAMA-SOCIAL` (FNR 151), `PAGAMENTO` (FNR 152), `AUDITORIA` (FNR 153).

## Arestas Programa-para-Programa

Nenhuma. Não há `CALLNAT` nem `INCLUDE` em nenhum dos 15 programas — portanto o grafo inter-program não tem arestas. Toda integração ocorre por DDM compartilhado (ver tabela abaixo).

## Tabela de Dependências (Programa-para-Dados)

| Programa      | Chama (CALLNAT) | Lê (READ/FIND) DDMs                      | Escreve (STORE/UPDATE) DDMs           | Observações (arquivo#linha)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                      |
| ------------- | --------------- | ---------------------------------------- | ------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| CADBENEF.NSN  | —               | BENEFICIARIO                             | BENEFICIARIO (STORE, UPDATE)          | FIND [L139](legado-sifap/natural-programs/CADBENEF.NSN#L139); STORE [L197](legado-sifap/natural-programs/CADBENEF.NSN#L197); FIND [L201](legado-sifap/natural-programs/CADBENEF.NSN#L201); UPDATE [L213](legado-sifap/natural-programs/CADBENEF.NSN#L213)                                                                                                                                                                                                                                                                        |
| CADDEPEND.NSN | —               | BENEFICIARIO (titular)                   | BENEFICIARIO (UPDATE)                 | FIND por CPF-TITULAR [L46](legado-sifap/natural-programs/CADDEPEND.NSN#L46), [L95](legado-sifap/natural-programs/CADDEPEND.NSN#L95), [L110](legado-sifap/natural-programs/CADDEPEND.NSN#L110); UPDATE [L120](legado-sifap/natural-programs/CADDEPEND.NSN#L120)                                                                                                                                                                                                                                                                   |
| CADPROG.NSN   | —               | PROGRAMA-SOCIAL                          | PROGRAMA-SOCIAL (STORE)               | FIND [L77](legado-sifap/natural-programs/CADPROG.NSN#L77); STORE [L102](legado-sifap/natural-programs/CADPROG.NSN#L102); FIND [L109](legado-sifap/natural-programs/CADPROG.NSN#L109)                                                                                                                                                                                                                                                                                                                                             |
| CONSBENF.NSN  | —               | BENEFICIARIO (CPF/NIS), PAGAMENTO        | —                                     | FIND por CPF [L88](legado-sifap/natural-programs/CONSBENF.NSN#L88); FIND por NIS [L92](legado-sifap/natural-programs/CONSBENF.NSN#L92); READ PAGAMENTO [L151](legado-sifap/natural-programs/CONSBENF.NSN#L151)                                                                                                                                                                                                                                                                                                                   |
| CALCBENF.NSN  | —               | BENEFICIARIO, PROGRAMA-SOCIAL            | PAGAMENTO (STORE)                     | FIND [L148](legado-sifap/natural-programs/CALCBENF.NSN#L148); FIND [L167](legado-sifap/natural-programs/CALCBENF.NSN#L167); STORE [L286](legado-sifap/natural-programs/CALCBENF.NSN#L286)                                                                                                                                                                                                                                                                                                                                        |
| CALCCORR.NSN  | —               | PAGAMENTO                                | PAGAMENTO (UPDATE)                    | READ por CPF-BENEF [L128](legado-sifap/natural-programs/CALCCORR.NSN#L128); UPDATE [L162](legado-sifap/natural-programs/CALCCORR.NSN#L162)                                                                                                                                                                                                                                                                                                                                                                                       |
| CALCDSCT.NSN  | —               | PAGAMENTO, BENEFICIARIO                  | PAGAMENTO (UPDATE)                    | FIND [L74](legado-sifap/natural-programs/CALCDSCT.NSN#L74); FIND [L88](legado-sifap/natural-programs/CALCDSCT.NSN#L88), [L108](legado-sifap/natural-programs/CALCDSCT.NSN#L108); FIND [L179](legado-sifap/natural-programs/CALCDSCT.NSN#L179); UPDATE [L181](legado-sifap/natural-programs/CALCDSCT.NSN#L181)                                                                                                                                                                                                                    |
| BATCHPGT.NSN  | —               | BENEFICIARIO, PAGAMENTO, PROGRAMA-SOCIAL | PAGAMENTO (STORE)                     | READ [L171](legado-sifap/natural-programs/BATCHPGT.NSN#L171); READ [L182](legado-sifap/natural-programs/BATCHPGT.NSN#L182); FIND [L202](legado-sifap/natural-programs/BATCHPGT.NSN#L202); FIND [L214](legado-sifap/natural-programs/BATCHPGT.NSN#L214); STORE [L335](legado-sifap/natural-programs/BATCHPGT.NSN#L335)                                                                                                                                                                                                            |
| BATCHCON.NSN  | —               | AUDITORIA, PAGAMENTO, WORK FILE 1 (CNAB) | PAGAMENTO (UPDATE), AUDITORIA (STORE) | READ AUDITORIA [L88](legado-sifap/natural-programs/BATCHCON.NSN#L88); READ WORK FILE 1 [L106](legado-sifap/natural-programs/BATCHCON.NSN#L106); FIND [L139](legado-sifap/natural-programs/BATCHCON.NSN#L139); UPDATE [L178](legado-sifap/natural-programs/BATCHCON.NSN#L178), [L185](legado-sifap/natural-programs/BATCHCON.NSN#L185), [L192](legado-sifap/natural-programs/BATCHCON.NSN#L192); STORE AUDITORIA [L249](legado-sifap/natural-programs/BATCHCON.NSN#L249), [L268](legado-sifap/natural-programs/BATCHCON.NSN#L268) |
| BATCHREL.NSN  | —               | PAGAMENTO, BENEFICIARIO                  | —                                     | READ [L105](legado-sifap/natural-programs/BATCHREL.NSN#L105); FIND [L112](legado-sifap/natural-programs/BATCHREL.NSN#L112)                                                                                                                                                                                                                                                                                                                                                                                                       |
| RELPGT.NSN    | —               | PAGAMENTO, BENEFICIARIO                  | —                                     | READ por COMPETENCIA [L82](legado-sifap/natural-programs/RELPGT.NSN#L82); FIND [L104](legado-sifap/natural-programs/RELPGT.NSN#L104)                                                                                                                                                                                                                                                                                                                                                                                             |
| RELAUDIT.NSN  | —               | AUDITORIA                                | —                                     | READ por DT-EVENTO [L92](legado-sifap/natural-programs/RELAUDIT.NSN#L92)                                                                                                                                                                                                                                                                                                                                                                                                                                                         |
| VALELEG.NSN   | —               | BENEFICIARIO, PROGRAMA-SOCIAL            | —                                     | FIND [L70](legado-sifap/natural-programs/VALELEG.NSN#L70); FIND [L88](legado-sifap/natural-programs/VALELEG.NSN#L88)                                                                                                                                                                                                                                                                                                                                                                                                             |
| VALBENEF.NSN  | —               | —                                        | —                                     | **Órfão** — só PERFORM internos (VALIDA-CPF-COMPLETO [L115](legado-sifap/natural-programs/VALBENEF.NSN#L115), VALIDA-DATA, VALIDA-NOME)                                                                                                                                                                                                                                                                                                                                                                                          |
| VALDOCS.NSN   | —               | —                                        | —                                     | **Órfão** — só PERFORM internos (VALIDA-CPF-DOC [L68](legado-sifap/natural-programs/VALDOCS.NSN#L68), VALIDA-RG, CHECK-DOC-ESPECIAL)                                                                                                                                                                                                                                                                                                                                                                                             |

> Descritores de busca usados em FIND/READ LOGICAL: `CPF`, `NIS` (CONSBENF), `COD-PROGRAMA`, `NUM-PAGTO`, `CPF-BENEF`, `COMPETENCIA`, `DT-EVENTO`, `SEQ-AUDIT`.

## Sub-rotinas Internas (PERFORM — intra-program, não geram aresta no grafo)

| Programa     | PERFORM (sub-rotinas internas)                                                                                                                                                                                        |
| ------------ | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| CADBENEF.NSN | VALIDA-CPF [L112](legado-sifap/natural-programs/CADBENEF.NSN#L112)                                                                                                                                                    |
| CADPROG.NSN  | CONSULTA-PROG [L57](legado-sifap/natural-programs/CADPROG.NSN#L57)                                                                                                                                                    |
| CONSBENF.NSN | MASCARA-CPF [L107](legado-sifap/natural-programs/CONSBENF.NSN#L107)                                                                                                                                                   |
| CALCBENF.NSN | DET-FAIXA-RENDA [L202](legado-sifap/natural-programs/CALCBENF.NSN#L202); CALC-DESCONTOS [L263](legado-sifap/natural-programs/CALCBENF.NSN#L263)                                                                       |
| CALCCORR.NSN | CALC-INDICE-ACUM [L149](legado-sifap/natural-programs/CALCCORR.NSN#L149)                                                                                                                                              |
| CALCDSCT.NSN | CALC-CONTRIB-SOCIAL [L99](legado-sifap/natural-programs/CALCDSCT.NSN#L99)                                                                                                                                             |
| BATCHPGT.NSN | DET-FAIXA-RENDA-BATCH [L262](legado-sifap/natural-programs/BATCHPGT.NSN#L262)                                                                                                                                         |
| BATCHCON.NSN | GRAVA-AUDITORIA-DIVERG [L167](legado-sifap/natural-programs/BATCHCON.NSN#L167); GRAVA-AUDITORIA-CONC [L201](legado-sifap/natural-programs/BATCHCON.NSN#L201)                                                          |
| BATCHREL.NSN | IMPRIME-CABECALHO [L172](legado-sifap/natural-programs/BATCHREL.NSN#L172)                                                                                                                                             |
| RELPGT.NSN   | IMPRIME-SUBTOTAL [L94](legado-sifap/natural-programs/RELPGT.NSN#L94); IMPRIME-CABECALHO [L145](legado-sifap/natural-programs/RELPGT.NSN#L145)                                                                         |
| RELAUDIT.NSN | IMPRIME-CAB-AUDIT [L165](legado-sifap/natural-programs/RELAUDIT.NSN#L165)                                                                                                                                             |
| VALELEG.NSN  | VERIF-ELEG-ESPECIFICA [L207](legado-sifap/natural-programs/VALELEG.NSN#L207)                                                                                                                                          |
| VALBENEF.NSN | VALIDA-CPF-COMPLETO [L115](legado-sifap/natural-programs/VALBENEF.NSN#L115); VALIDA-DATA [L125](legado-sifap/natural-programs/VALBENEF.NSN#L125); VALIDA-NOME [L135](legado-sifap/natural-programs/VALBENEF.NSN#L135) |
| VALDOCS.NSN  | VALIDA-CPF-DOC [L68](legado-sifap/natural-programs/VALDOCS.NSN#L68); VALIDA-RG [L78](legado-sifap/natural-programs/VALDOCS.NSN#L78); CHECK-DOC-ESPECIAL [L88](legado-sifap/natural-programs/VALDOCS.NSN#L88)          |

## Referências Quebradas

- Nenhuma aresta `CALLNAT`/`INCLUDE` existe, logo não há alvo inexistente a reportar.
- `BATCHCON.NSN` lê **WORK FILE 1** (arquivo de retorno CNAB) [L106](legado-sifap/natural-programs/BATCHCON.NSN#L106) — entrada **externa** à base Adabas, não é um DDM.
- Linhas comentadas (ignoradas, não são arestas reais): `READ WORK FILE 2` [L213](legado-sifap/natural-programs/BATCHCON.NSN#L213) e `PERFORM CONCILIA-REAL` [L222](legado-sifap/natural-programs/BATCHCON.NSN#L222) em BATCHCON.NSN.

## Dependências Circulares

- **Nenhuma.** Sem `CALLNAT`, não existe ciclo de chamada entre programas.
- **Atenção (contenção de dados, não ciclo):** o DDM **PAGAMENTO** é escrito por `CALCBENF`/`BATCHPGT` (STORE) e alterado por `CALCCORR`/`CALCDSCT`/`BATCHCON` (UPDATE). A ordem de execução entre esses programas é crítica — candidata a mistério (`/catalog-mysteries`).

## Programas Órfãos

Como não há `CALLNAT`, todos os programas são pontos de entrada independentes. Destacam-se como **isolados também do grafo de dados** (sem nenhuma aresta de leitura/escrita de DDM):

- **`VALBENEF.NSN`** — nenhum acesso a DDM, nenhum chamador. Apenas validação interna (CPF/data/nome).
- **`VALDOCS.NSN`** — nenhum acesso a DDM, nenhum chamador. Apenas validação de documentos.

> Provavelmente foram concebidos como subprogramas reutilizáveis (CALLNAT), mas no código atual nada os invoca. Registrar em `mysteries-found.md`.

## Observações

- **Programas no escopo:** 15. **Arestas programa-para-programa:** 0. **Arestas programa-para-dados:** 22 (em 13 programas; 2 órfãos).
- **Programa mais conectado:** `BATCHCON.NSN` e `BATCHPGT.NSN` (3 DDMs cada; BATCHCON ainda lê WORK FILE 1 externo).
- **DDM mais acessado:** **PAGAMENTO** (lido/escrito por 8 programas: BATCHPGT, BATCHCON, BATCHREL, CALCBENF, CALCCORR, CALCDSCT, CONSBENF, RELPGT) — hub de dados do sistema, seguido de **BENEFICIARIO** (8 leitores/escritores).
- **Programas isolados:** `VALBENEF.NSN`, `VALDOCS.NSN`.
- **Implicação para o Estágio 2/3:** os bounded contexts emergem da **propriedade dos DDMs**, não de cadeias de chamada. PAGAMENTO concentra escrita de 5 programas — forte candidato a núcleo de um contexto "Pagamento/Folha".

---

### Continuar a leitura

<table width="100%">
<tr>
<td width="50%" valign="top" align="left">
<sub><strong>← ANTERIOR</strong></sub><br/>
<a href="business-rules-catalog.md"><strong>business-rules-catalog.md</strong></a><br/>
<sub>Catálogo de regras.</sub>
</td>
<td width="50%" valign="top" align="right">
<sub><strong>PRÓXIMO →</strong></sub><br/>
<a href="discovery-report.md"><strong>discovery-report.md</strong></a><br/>
<sub>Síntese final.</sub>
</td>
</tr>
</table>

<sub>↑ <a href="README.md">Voltar ao Kit PT-BR</a></sub>
