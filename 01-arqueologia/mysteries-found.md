<!-- markdownlint-disable MD013 MD025 MD026 MD028 MD029 MD034 MD040 MD051 MD060 -->

# Mistérios Encontrados — SIFAP Legado

![ESTÁGIO 01 Arqueologia](https://img.shields.io/badge/ESTÁGIO-01%20Arqueologia-F25022?style=for-the-badge) ![TIPO Worksheet](https://img.shields.io/badge/TIPO-Worksheet-1A1A1A?style=for-the-badge) ![PREENCHA Durante S1](https://img.shields.io/badge/PREENCHA-Durante%20S1-737373?style=for-the-badge)

> 🗺 **Você está aqui:** [Kit PT-BR](../README.md) → [Estágio 1](README.md) → **mysteries-found**

> **Para quem é isto?** Este é um **artefato preenchido pelo time** durante o Estágio 1 (Arqueologia).
>
> **O que você terá ao final do estágio:**
>
> 1. Este documento totalmente preenchido com os dados reais do legado SIFAP
> 2. Rastreabilidade para `01-arqueologia/legado-sifap/` (programas `.NSN` e DDMs)
> 3. Base de evidência usada nas EARS do Estágio 2 (`source_legacy:`)
>
> 📘 **Guia passo a passo:** [`GUIDE.md`](GUIDE.md).

> Registre aqui toda lógica, comportamento ou código que o time não conseguiu explicar.
> "Mistérios" são trechos de código sem documentação, com lógica não-óbvia ou que parecem workarounds.
>
> **Cota mínima para passar pelo portão do Estágio 2:** 5 mistérios documentados.

## O que conta como "mistério"?

- Código que faz algo inesperado sem comentário explicando por quê
- Valores hardcoded sem explicação (números mágicos)
- Lógica condicional que parece um workaround ou gambiarra
- Campos no DDM que não são usados por nenhum programa
- Programas que existem mas não são chamados por ninguém
- Comportamento diferente entre o que a documentação diz e o que o código faz
- Easter eggs deixados pelos desenvolvedores originais

## Níveis de Confiança

| Nível     | Significado                                         |
| --------- | --------------------------------------------------- |
| **ALTA**  | Temos certeza de que há algo estranho aqui          |
| **MÉDIA** | Parece suspeito, mas pode ter explicação            |
| **BAIXA** | Pode ser intencional, mas não conseguimos confirmar |

## Mistérios Catalogados

> Coletado via `/catalog-mysteries` dos marcadores `<!-- mystery: ... -->` em [business-rules-catalog.md](business-rules-catalog.md) (15/15 programas) cruzado com [legacy-docs/REGRAS-NEGOCIO-2012.md](legado-sifap/legacy-docs/REGRAS-NEGOCIO-2012.md). Ordenado por severidade (Crítico primeiro).
>
> **Resumo:** Total **17** · blocks-stage-2 (Crítico) **7** · needs-investigation (Alto) **5** · needs-facilitator (Médio) **3** · parked (Baixo) **2**. ✅ **3 mistérios resolvidos** durante a leitura (MYS-001 FATOR-K, MYS-005 região 99, MYS-006 limite dep).

| ID          | Descrição                                                                                                                                                                                               | Onde Encontrado                                                                                                                                        | Impacto Potencial                                                                                    | Classificação · Severidade    |
| ----------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------ | ---------------------------------------------------------------------------------------------------- | ----------------------------- |
| MYS-001     | Fórmula do benefício é **multiplicativa** (`BASE × FATOR-REG × FATOR-FAM × FATOR-RND × FATOR-IDADE × (1+REAJUSTE)`), mas a doc RN-013 registra fórmula **aditiva**. Provável "FATOR-K" nunca explicado. | [CALCBENF.NSN#L225-L229](legado-sifap/natural-programs/CALCBENF.NSN#L225) · BR BENF-1 · RN-013                                                         | Valor de TODO benefício calculado errado se a EARS usar a fórmula da doc.                            | blocks-stage-2 · 🔴 Crítico   |
| MYS-002     | Teto de 30% **trunca o acumulado dentro do laço** (depende da ordem dos itens no PE) e **não grava auditoria** — diverge de RN-021 ("rejeita, processa sem descontos, gera auditoria").                 | [CALCDSCT.NSN#L165-L169](legado-sifap/natural-programs/CALCDSCT.NSN#L165) · BR DSCT-7 · RN-021                                                         | Valor de desconto e trilha de auditoria divergentes do esperado.                                     | blocks-stage-2 · 🔴 Crítico   |
| MYS-003     | Tabela IPCA só carrega **2010–2012** (comentário diz "ÚLTIMA CARGA: 2014"); competências 2013+ retornam acumulado 1,0 → correção **zero, silenciosa**.                                                  | [CALCCORR.NSN#L55-L95](legado-sifap/natural-programs/CALCCORR.NSN#L55) · BR CORR-4                                                                     | Correção retroativa moderna fica incorreta sem erro visível.                                         | blocks-stage-2 · 🔴 Crítico   |
| MYS-004     | Contribuição social é somada **fora** do laço do teto (escapa dos 30%); tipo `C` não é tratado no `DECIDE` (cai em NONE); alíquotas 3/5/7/9% divergem do material de referência (3/5/7,5/10).           | [CALCDSCT.NSN#L96-L105](legado-sifap/natural-programs/CALCDSCT.NSN#L96), [#L58-L65](legado-sifap/natural-programs/CALCDSCT.NSN#L58) · BR DSCT-2/DSCT-8 | Regra financeira: total de desconto incorreto.                                                       | blocks-stage-2 · 🔴 Crítico   |
| MYS-005     | **Bypass de elegibilidade por região 99**: doc relata trecho em VALELEG que desvia toda validação quando `REGIAO=99`; em CALCBENF cai no `ELSE` (fator 1,0). Origem desconhecida.                       | doc 2012 §4.2/§6 · [CALCBENF.NSN#L179-L184](legado-sifap/natural-programs/CALCBENF.NSN#L179) · BR BENF-3                                               | Beneficiários podem burlar validação. Investigar `VALELEG.NSN`; buscar `99` em todos os `.NSN`.      | needs-investigation · 🟠 Alto |
| MYS-006     | Limite de dependentes inconsistente: RN-004/Manual 2008 dizem máx **3**; CALCBENF aceita `>4` sem teto. Doc registra indício de mudança para 5.                                                         | [CALCBENF.NSN#L186-L199](legado-sifap/natural-programs/CALCBENF.NSN#L186) · BR BENF-4 · RN-004                                                         | Fator familiar pode inflar benefício além do previsto. Conferir validação em `CADBENEF`/`CADDEPEND`. | needs-investigation · 🟠 Alto |
| MYS-007     | Desconto **duplicado/divergente**: CALCBENF aplica 3% simplificado (>500) na subrotina `CALC-DESCONTOS` ("VER CALCDSCT P/ COMPLETO"), enquanto CALCDSCT faz o cálculo completo. Qual prevalece?         | [CALCBENF.NSN#L263](legado-sifap/natural-programs/CALCBENF.NSN#L263) · BR BENF-12                                                                      | Pagamento pode gravar desconto errado. Rastrear ordem em `BATCHPGT.NSN` (doc §5.1).                  | needs-investigation · 🟠 Alto |
| MYS-008     | Cálculo proporcional (**pro rata**) citado na doc para início no meio do mês, mas não encontrado no CALCBENF lido.                                                                                      | doc 2012 §2.1/§6                                                                                                                                       | Benefícios de início parcial podem ser pagos cheios. Reler CALCBENF; pode estar em outro programa.   | needs-investigation · 🟠 Alto |
| MYS-009     | **13º e abono natalino** só no código: 13º (`BASE × FATOR-REG × FATOR-IDADE`) e abono +15% (dezembro, programas tipo `A`) sem documentação.                                                             | [CALCBENF.NSN#L242-L256](legado-sifap/natural-programs/CALCBENF.NSN#L242) · BR BENF-8/BENF-9                                                           | Regra sazonal de alto valor sem validação de negócio. Confirmar com gestor.                          | needs-facilitator · 🟡 Médio  |
| MYS-010     | Fator idade `<18` (1,05) é maior que o de adultos (1,0). Sem racional documentado.                                                                                                                      | [CALCBENF.NSN#L204-L219](legado-sifap/natural-programs/CALCBENF.NSN#L204) · BR BENF-6                                                                  | Possível regra intencional (menor dependente?) ou erro. Perguntar a facilitador.                     | needs-facilitator · 🟡 Médio  |
| MYS-011     | Bloco "Plano Verão" (1989–1991, multiplicadores 2,7500 e 1,4289) em **código morto** comentado.                                                                                                         | [CALCCORR.NSN#L97-L110](legado-sifap/natural-programs/CALCCORR.NSN#L97) · BR CORR-5                                                                    | Nenhum impacto atual. Documentar e não reimplementar.                                                | parked · ⚪ Baixo             |
| MYS-012     | Mismatch de códigos de tipo de desconto: RN-022 usa `01–05`; código usa letras `J/P/I/S/A/C`. Lista da doc incompleta.                                                                                  | [CALCDSCT.NSN#L122-L162](legado-sifap/natural-programs/CALCDSCT.NSN#L122) · BR DSCT-3 · RN-022                                                         | Confusão de mapeamento no Estágio 3. Alinhar letras→tipos no glossário.                              | parked · ⚪ Baixo             |
| **MYS-013** | **`BATCHPGT` reimplementa o cálculo de `CALCBENF`** (fatores, 13º, abono) em vez de chamá-lo — duas fontes de verdade que podem divergir silenciosamente.                                               | [BATCHPGT.NSN#L240-L305](legado-sifap/natural-programs/BATCHPGT.NSN#L240) · BR BPGT-3                                                                  | 🔴 A folha mensal pode calcular valor diferente do CALCBENF avulso.                                  | blocks-stage-2 · 🔴 Crítico   |
| **MYS-014** | **A folha mensal (`BATCHPGT`) não usa `CALCDSCT`** — aplica só o desconto simplificado de 3%, ignorando teto 30%, judicial, contribuição e consignações.                                                | [BATCHPGT.NSN#L307-L312](legado-sifap/natural-programs/BATCHPGT.NSN#L307) · BR BPGT-4                                                                  | 🔴 Descontos reais ausentes da folha de produção.                                                    | blocks-stage-2 · 🔴 Crítico   |
| **MYS-015** | **`RELAUDIT` omite ações `EX` (exclusões)** da exibição — auditoria que esconde exclusões. O próprio DDM AUDITORIA alerta sobre isso.                                                                   | [RELAUDIT.NSN#L101-L106](legado-sifap/natural-programs/RELAUDIT.NSN#L101) · BR RAUD-1                                                                  | 🔴 Bloqueador de compliance (IN-TCU 63/2010).                                                        | blocks-stage-2 · 🔴 Crítico   |
| **MYS-016** | **Status idoso >75 → `'S'`** em CADBENEF: beneficiário com mais de 75 anos vira status `'S'` (suspenso), que VALELEG trata como inelegível.                                                             | [CADBENEF.NSN#L182-L185](legado-sifap/natural-programs/CADBENEF.NSN#L182) · BR CADB-4                                                                  | 🔴 Idosos podem perder elegibilidade automaticamente. Intencional?                                   | blocks-stage-2 · 🔴 Crítico   |
| MYS-017     | **Prefixos de documento especiais** (`000,001,002,010,011,099,100,999`) com tratamento `CHECK-DOC-ESPECIAL` em VALDOCS, sem documentação; `999`/`000` parecem bypass de teste.                          | [VALDOCS.NSN#L48-L57](legado-sifap/natural-programs/VALDOCS.NSN#L48) · BR VALD-2                                                                       | 🟠 Possível backdoor de validação. Ler `CHECK-DOC-ESPECIAL` completo.                                | needs-investigation · 🟠 Alto |
| MYS-018     | **`BATCHPGT` grava status `'G'`** (gerado), mas a doc §5.1 diz `'P'` (pendente) — máquina de estados de pagamento divergente.                                                                           | [BATCHPGT.NSN#L330-L336](legado-sifap/natural-programs/BATCHPGT.NSN#L330) · BR BPGT-2                                                                  | 🟡 Ciclo de vida do pagamento incerto.                                                               | needs-facilitator · 🟡 Médio  |

## Log de Resolução

| ID                | Resolução                                                                                                                                                                                                             | Resolvido Por                      | Data       |
| ----------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------- | ---------- |
| MYS-001 (parcial) | **FATOR-K localizado:** é `1,00 + FATOR-REAJUSTE × 0,347215`, aplicado no **cadastro do programa** (CADPROG L95-L97), gravando VLR-BASE já ajustado. Resta confirmar a divergência fórmula aditiva vs multiplicativa. | @archaeologist + leitura CADPROG   | 10/06/2026 |
| MYS-005           | **Confirmado no código:** `IF COD-REGIAO = 99` em VALELEG L143-L148 pula toda a validação de elegibilidade. Origem ("INC REGIAO 99", 2013) sem justificativa de negócio.                                              | @archaeologist + leitura VALELEG   | 10/06/2026 |
| MYS-006           | **Confirmado:** o limite real é **5** dependentes (CADDEPEND L62-L65), não 3 (doc RN-004). Validar o correto com o gestor.                                                                                            | @archaeologist + leitura CADDEPEND | 10/06/2026 |

## Decisões de Resolução do Estágio 2 (`@architect`)

> **Princípio aplicado:** o código em produção é a fonte de verdade. Onde a documentação diverge do código, **o código prevalece** (é o comportamento real há 29 anos). Onde há **violação legal** ou **bug evidente**, a resolução marca como correção (não-paridade) e exige **sign-off de negócio/facilitador** antes de virar EARS. Itens marcados 🖊️ ainda precisam de confirmação do gestor.

| ID          | Decisão de resolução                                                                                                                                                                                                                                                                                                        | Tipo                                | Status                               |
| ----------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------- | ------------------------------------ |
| **MYS-001** | A fórmula **multiplicativa** (`BASE × FATOR-REG × FATOR-FAM × FATOR-RND × FATOR-IDADE × (1+REAJUSTE)`) é a **canônica** — é o que roda em CALCBENF e BATCHPGT. A doc RN-013 (aditiva) está desatualizada. **FATOR-K = 0,347215** aplicado no cadastro do programa (CADPROG). As EARS de cálculo usarão a fórmula do código. | Paridade (código vence doc)         | ✅ Resolvido                         |
| **MYS-002** | Comportamento canônico = **truncar** o desconto no teto de 30% (como o código faz), **não** rejeitar o pagamento como dizia a doc. **Correção:** gravar evento de auditoria no truncamento (o código atual não grava).                                                                                                      | Paridade + correção de conformidade | ✅ Resolvido (auditoria via ADR-003) |
| **MYS-003** | Tabela IPCA hardcoded é **dívida técnica**. Resolução: **externalizar** os índices para fonte configurável; competência sem índice deve **falhar explicitamente** (erro), nunca retornar correção zero silenciosa.                                                                                                          | Correção de bug                     | ✅ Resolvido (design)                |
| **MYS-004** | Alíquotas de contribuição do **código** (3/5/7/9%) são as canônicas; a contribuição entra antes do teto e o teto de 30% aplica-se só aos não-judiciais. ✅ **Gestor confirmou** as alíquotas vigentes (10/06/2026).                                                                                                         | Paridade (confirmada)               | ✅ Resolvido                         |
| **MYS-005** | Bypass região 99 = **não portar**. ✅ **Gestor confirmou** (10/06/2026): não há caso de negócio legítimo; o bypass é removido no sistema novo.                                                                                                                                                                              | Correção (confirmada)               | ✅ Resolvido                         |
| **MYS-006** | Limite de dependentes: adotar **5** (comportamento atual, CADDEPEND). ✅ **Gestor confirmou** o limite **5** (10/06/2026). A constraint da tabela `dependent` (ADR-001) usará 5.                                                                                                                                            | Paridade (confirmada)               | ✅ Resolvido                         |
| **MYS-016** | Status `'S'` automático para idoso >75 = **bug**; **não preservar**. ✅ **Gestor confirmou** (10/06/2026): idade avançada não suspende benefício; regra removida.                                                                                                                                                           | Correção de bug (confirmada)        | ✅ Resolvido                         |
| **MYS-017** | Prefixos de documento especiais (`000/999`) = provável backdoor de teste. Resolução: **não portar**; a validação de documentos não terá bypass por prefixo.                                                                                                                                                                 | Correção (segurança)                | ✅ Resolvido (design)                |
| **MYS-018** | Status de pagamento: máquina de estados explícita; o `'G'` (gerado) do código vira o estado inicial canônico mapeado para um enum documentado (a doc dizia `'P'`).                                                                                                                                                          | Paridade (código vence doc)         | ✅ Resolvido (design)                |

## Detalhamento dos Mistérios

### MYS-001: [Título do Mistério]

- **Arquivo**: `01-arqueologia/legado-sifap/natural-programs/ARQUIVO.NSN#L<inicio>-L<fim>`
- **Trecho de código**:

```natural
* Cole aqui o trecho relevante
```

- **O que esperávamos**: [comportamento esperado]
- **O que o código faz**: [comportamento real]
- **Hipótese do time**: [melhor palpite]
- **Risco se ignorarmos**: [o que pode dar errado na migração]

---

> Copie o bloco acima para cada mistério encontrado.

## Easter Eggs

> Dica: existem **3 easter eggs** escondidos no código legado. Registre aqui os que encontrar:

1. [ ] Easter Egg 1: \_\_\_
2. [ ] Easter Egg 2: \_\_\_
3. [ ] Easter Egg 3: \_\_\_

## Resumo

- Total de mistérios encontrados: \_\_\_
- Confiança alta: \_\_\_
- Confiança média: \_\_\_
- Confiança baixa: \_\_\_
- Easter eggs encontrados: \_\_\_ / 3

---

### Continuar a leitura

<table width="100%">
<tr>
<td width="50%" valign="top" align="left">
<sub><strong>← ANTERIOR</strong></sub><br/>
<a href="mysteries-checklist.md"><strong>mysteries-checklist.md</strong></a><br/>
<sub>Lista do que procurar.</sub>
</td>
<td width="50%" valign="top" align="right">
<sub><strong>PRÓXIMO →</strong></sub><br/>
<a href="discovery-report.md"><strong>discovery-report.md</strong></a><br/>
<sub>Síntese final.</sub>
</td>
</tr>
</table>

<sub>↑ <a href="README.md">Voltar ao Kit PT-BR</a></sub>
