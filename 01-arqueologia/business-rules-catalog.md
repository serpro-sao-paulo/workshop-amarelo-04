<!-- markdownlint-disable MD013 MD025 MD026 MD028 MD029 MD034 MD040 MD051 MD060 -->

# Catálogo de Regras de Negócio — SIFAP Legado

![ESTÁGIO 01 Arqueologia](https://img.shields.io/badge/ESTÁGIO-01%20Arqueologia-F25022?style=for-the-badge) ![TIPO Worksheet](https://img.shields.io/badge/TIPO-Worksheet-1A1A1A?style=for-the-badge) ![PREENCHA Durante S1](https://img.shields.io/badge/PREENCHA-Durante%20S1-737373?style=for-the-badge)

> 🗺 **Você está aqui:** [Kit PT-BR](../README.md) → [Estágio 1](README.md) → **business-rules-catalog**

> **Para quem é isto?** Este é um **artefato preenchido pelo time** durante o Estágio 1 (Arqueologia).
>
> **O que você terá ao final do estágio:**
>
> 1. Este documento totalmente preenchido com os dados reais do legado SIFAP
> 2. Rastreabilidade para `01-arqueologia/legado-sifap/` (programas `.NSN` e DDMs)
> 3. Base de evidência usada nas EARS do Estágio 2 (`source_legacy:`)
>
> 📘 **Guia passo a passo:** [`GUIDE.md`](GUIDE.md).

> Registre aqui todas as regras de negócio extraídas do código Natural/Adabas.
> Cada regra precisa ter rastreabilidade até o código-fonte.
>
> **REGRA DURA:** linhas com `Programa Fonte` vazio são **inválidas** e não contam para o gate do Estágio 2. Use o formato `01-arqueologia/legado-sifap/natural-programs/ARQUIVO.NSN#L<inicio>-L<fim>` sempre que possível. Mínimo aceito: nome do arquivo .NSN.

## Como pensar em "regra de negócio"

O que conta:

- Um `IF` que decide algo no domínio (ex.: _"se a UF é do Nordeste e o programa é Seca, valor base × 1.2"_)
- Uma constante numérica sem explicação (ex.: `0.075` num cálculo de imposto)
- Uma transição de status com regra (ex.: _"só de A para S, nunca de I para A"_)
- Um tratamento especial para um caso (ex.: _"se o CPF começa com 999, é teste"_)

O que NÃO conta: paginação de relatório, formatação de saída, manipulação de cursor Adabas, abertura de arquivo. Ignore esses detalhes de implementação.

## Níveis de Risco

| Nível       | Descrição                                                     |
| ----------- | ------------------------------------------------------------- |
| **CRÍTICO** | Regra financeira ou de segurança — erro causa prejuízo direto |
| **ALTO**    | Regra de negócio central — afeta fluxo principal              |
| **MÉDIO**   | Regra de validação ou formatação — afeta qualidade dos dados  |
| **BAIXO**   | Regra de apresentação ou conveniência — impacto limitado      |

## Regras Encontradas

| ID     | Regra de Negócio | Programa Fonte | Campos DDM | Nível de Risco | Notas |
| ------ | ---------------- | -------------- | ---------- | -------------- | ----- |
| BR-001 |                  |                |            |                |       |
| BR-002 |                  |                |            |                |       |
| BR-003 |                  |                |            |                |       |
| BR-004 |                  |                |            |                |       |
| BR-005 |                  |                |            |                |       |
| BR-006 |                  |                |            |                |       |
| BR-007 |                  |                |            |                |       |
| BR-008 |                  |                |            |                |       |
| BR-009 |                  |                |            |                |       |
| BR-010 |                  |                |            |                |       |
| BR-011 |                  |                |            |                |       |
| BR-012 |                  |                |            |                |       |
| BR-013 |                  |                |            |                |       |
| BR-014 |                  |                |            |                |       |
| BR-015 |                  |                |            |                |       |

> Adicione mais linhas conforme necessário. Lembre-se: existem **10 regras escondidas** no código!

## Exemplo de linha bem preenchida

| ID     | Regra de Negócio                                                                        | Programa Fonte                                                        | Campos DDM                                                               | Nível de Risco | Notas                                      |
| ------ | --------------------------------------------------------------------------------------- | --------------------------------------------------------------------- | ------------------------------------------------------------------------ | -------------- | ------------------------------------------ |
| BR-013 | Desconto total não pode exceder 30% do valor bruto, exceto descontos judiciais (tipo J) | `01-arqueologia/legado-sifap/natural-programs/CALCDSCT.NSN#L142-L148` | `PAGAMENTO.VLR-BRUTO`, `PAGAMENTO.VLR-TOTAL-DSCT`, `PAGAMENTO.TIPO-DSCT` | CRÍTICO        | Regra financeira. Tipo 'J' = exceção legal |

## Regras por Categoria

### Cálculos Financeiros

<!-- Liste aqui as regras relacionadas a cálculos de valores, benefícios, etc. -->

### Validações de Status

<!-- Liste aqui as regras de transição de status (A, S, C, I, D) -->

### Regras de Autorização

<!-- Liste aqui as regras de quem pode fazer o quê -->

### Regras de Negócio Temporais

<!-- Liste aqui regras com prazos, datas-limite, períodos -->

---

# Extração por Programa (Par 3 · Cálculo)

> Lote extraído via `/extract-business-rules` lendo o código real dos 3 programas de Cálculo, com cruzamento contra `legacy-docs/REGRAS-NEGOCIO-2012.md`. Classificação: **Confirmada** (bate com doc), **Inferida** (só código, sem suporte documental) ou **Mistério** (lógica/constante sem explicação). Números de linha conferidos contra âncoras de `FIND`/`PERFORM`/`STORE`/`UPDATE`.

## Regras de CALCDSCT.NSN

| #      | Declaração da Regra                                                                                                                                                                   | Candidato EARS        | Fonte                                                                                                                                                               | Classificação  | Notas                                                                                                                                                                                                                          |
| ------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| DSCT-1 | O total de descontos **não** judiciais é limitado a 30% do valor bruto; descontos judiciais (tipo `J`) não têm teto.                                                                  | Unwanted/State-driven | [CALCDSCT.NSN#L102](legado-sifap/natural-programs/CALCDSCT.NSN#L102), [#L165-L169](legado-sifap/natural-programs/CALCDSCT.NSN#L165)                                 | **Confirmada** | RN-021 documenta os 30%; a exceção judicial era nota não confirmada — agora confirmada no código (DECIDE `J` em [#L123-L132](legado-sifap/natural-programs/CALCDSCT.NSN#L123)). 🔴 CRÍTICO                                     |
| DSCT-2 | Contribuição social obrigatória progressiva por faixa de bruto: ≤500 = 3%, ≤1000 = 5%, ≤2000 = 7%, acima = 9%.                                                                        | Ubiquitous            | carga [#L58-L65](legado-sifap/natural-programs/CALCDSCT.NSN#L58); subrotina `CALC-CONTRIB-SOCIAL` chamada em [#L99](legado-sifap/natural-programs/CALCDSCT.NSN#L99) | **Inferida**   | RN-022 cita "contribuição" mas não as alíquotas. Alteração 2015 "NOVAS ALIQUOTAS". <!-- mystery: alíquota topo 0.09 e faixa 0.07 divergem do exemplo do kit (3/5/7,5/10) --> 🔴 CRÍTICO                                        |
| DSCT-3 | Tipos de desconto tratados (DECIDE): `J` judicial, `P` pensão, `I` imposto, `S` sindical, `A` administrativo; cada um usa valor fixo se `VLR-DSCT>0`, senão percentual sobre o bruto. | Event-driven          | [#L122-L162](legado-sifap/natural-programs/CALCDSCT.NSN#L122)                                                                                                       | **Inferida**   | RN-022 lista códigos numéricos 01-04; o código usa letras `J/P/I/S/A` (mismatch). 🟠 ALTO                                                                                                                                      |
| DSCT-4 | Desconto sindical é fixo em 1% do valor bruto.                                                                                                                                        | Event-driven          | [#L147-L150](legado-sifap/natural-programs/CALCDSCT.NSN#L147)                                                                                                       | **Inferida**   | Magic number `0.01`. Não consta na doc. 🟡 MÉDIO                                                                                                                                                                               |
| DSCT-5 | Um item de desconto é ignorado se já expirou (`DT-FIM < hoje`) ou ainda não vigora (`DT-INICIO > hoje`).                                                                              | State-driven          | [#L112-L118](legado-sifap/natural-programs/CALCDSCT.NSN#L112)                                                                                                       | **Inferida**   | Vigência por item no grupo PE. Não documentada. 🟡 MÉDIO                                                                                                                                                                       |
| DSCT-6 | O total de desconto é truncado (não arredondado) para 2 casas decimais.                                                                                                               | Ubiquitous            | [#L174-L176](legado-sifap/natural-programs/CALCDSCT.NSN#L174)                                                                                                       | **Confirmada** | RN-014 (truncamento, padrão mainframe). 🟡 MÉDIO                                                                                                                                                                               |
| DSCT-7 | O teto de 30% é aplicado **dentro do laço, de forma cumulativa por item**, truncando o acumulado — não rejeita o pagamento.                                                           | Unwanted              | [#L165-L169](legado-sifap/natural-programs/CALCDSCT.NSN#L165)                                                                                                       | **Mistério**   | <!-- mystery: RN-021 diz que excesso é "rejeitado e processado sem descontos, gerando auditoria", mas o código TRUNCA para o teto; comportamento depende da ordem dos itens no PE e nenhuma auditoria é gravada --> 🔴 CRÍTICO |
| DSCT-8 | A contribuição social (DSCT-2) é somada **antes** do teto ser calculado e **fora** do laço que aplica o teto.                                                                         | Ubiquitous            | [#L96-L105](legado-sifap/natural-programs/CALCDSCT.NSN#L96)                                                                                                         | **Mistério**   | <!-- mystery: contribuição obrigatória escapa do teto de 30%; tipo 'C' (contribuição) do DDM TIPO-DSCT não é tratado no DECIDE (cai em NONE/IGNORE) --> 🟠 ALTO                                                                |

## Regras de CALCBENF.NSN

| #       | Declaração da Regra                                                                                                                                   | Candidato EARS        | Fonte                                                                                                                                               | Classificação  | Notas                                                                                                                                                                                           |
| ------- | ----------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------- | -------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| BENF-1  | Valor do benefício mensal = `VLR-BASE × FATOR-REG × FATOR-FAM × FATOR-RND × FATOR-IDADE`, depois `× (1 + FATOR-REAJUSTE)` do programa.                | Ubiquitous            | [CALCBENF.NSN#L225-L229](legado-sifap/natural-programs/CALCBENF.NSN#L225)                                                                           | **Mistério**   | <!-- mystery: RN-013 documenta fórmula ADITIVA (base + acréscimo×dependentes); o código real é MULTIPLICATIVO com 4 fatores — provável "FATOR-K" citado e nunca explicado na doc --> 🔴 CRÍTICO |
| BENF-2  | O cálculo só ocorre para beneficiário com `STATUS = 'A'` (ativo); caso contrário é rejeitado.                                                         | Unwanted/State-driven | [#L160-L163](legado-sifap/natural-programs/CALCBENF.NSN#L160)                                                                                       | **Confirmada** | Elegibilidade (situação ativa) — doc seção 4.2 e batch. 🟠 ALTO                                                                                                                                 |
| BENF-3  | Fator regional por UF via tabela de 27 posições (Nordeste ~1,32–1,40; Sudeste/Sul ~1,03–1,12); região fora de 1–25 usa fator 1,0000.                  | State-driven          | tabela [#L91-L117](legado-sifap/natural-programs/CALCBENF.NSN#L91); uso [#L179-L184](legado-sifap/natural-programs/CALCBENF.NSN#L179)               | **Inferida**   | Não documentada. Região 99 cai no `ELSE` (1,0) — liga-se ao mistério do "bypass região 99". 🟠 ALTO                                                                                             |
| BENF-4  | Fator familiar por dependentes: 0 = 1,0; 1–2 = 1,0 + 5% por dep; 3–4 = 1,10 + 3% por dep extra; >4 = 1,16 + 2% por dep extra.                         | State-driven          | [#L186-L199](legado-sifap/natural-programs/CALCBENF.NSN#L186)                                                                                       | **Inferida**   | <!-- mystery: código aceita >4 dependentes sem teto, mas RN-004 diz máximo 3; confirma indício de "limite alterado" --> 🟠 ALTO                                                                 |
| BENF-5  | Fator de renda por faixa: ≤300 = 1,0; ≤600 = 0,85; ≤1000 = 0,70; ≤1500 = 0,55; acima = 0,40 (primeira faixa cujo teto ≥ renda).                       | State-driven          | tabela [#L120-L129](legado-sifap/natural-programs/CALCBENF.NSN#L120); `DET-FAIXA-RENDA` em [#L202](legado-sifap/natural-programs/CALCBENF.NSN#L202) | **Confirmada** | RN-018 (ordem crescente, primeira faixa ≥ renda). 🟠 ALTO                                                                                                                                       |
| BENF-6  | Fator idade: ≥65 = 1,15; ≥60 = 1,10; <18 = 1,05; senão 1,0.                                                                                           | State-driven          | [#L204-L219](legado-sifap/natural-programs/CALCBENF.NSN#L204)                                                                                       | **Inferida**   | <!-- mystery: por que <18 tem fator (1,05) maior que adulto (1,0)? sem doc --> 🟡 MÉDIO                                                                                                         |
| BENF-7  | Competência inválida (mês < 1 ou > 12) é rejeitada.                                                                                                   | Unwanted              | [#L141-L144](legado-sifap/natural-programs/CALCBENF.NSN#L141)                                                                                       | **Inferida**   | Validação de entrada. 🟡 MÉDIO                                                                                                                                                                  |
| BENF-8  | Em dezembro (mês = 12) é calculado o 13º: `VLR-BASE × FATOR-REG × FATOR-IDADE`, somado ao bruto; tipo de pagamento marcado `D`.                       | Event-driven          | [#L242-L248](legado-sifap/natural-programs/CALCBENF.NSN#L242)                                                                                       | **Mistério**   | <!-- mystery: doc seção 6 lista cálculo do 13º como NÃO documentado (Alta prioridade); fórmula só no código --> 🟠 ALTO                                                                         |
| BENF-9  | Abono natalino = +15% do benefício, apenas em dezembro e apenas para programas `TIPO = 'A'`.                                                          | Event-driven/Optional | [#L250-L256](legado-sifap/natural-programs/CALCBENF.NSN#L250)                                                                                       | **Mistério**   | <!-- mystery: abono natalino não documentado (doc seção 6); magic number 0,15 --> 🟠 ALTO                                                                                                       |
| BENF-10 | Valor líquido nunca é negativo: se `BRUTO − DESCONTO < 0`, líquido = 0.                                                                               | Unwanted              | [#L266-L269](legado-sifap/natural-programs/CALCBENF.NSN#L266)                                                                                       | **Inferida**   | Piso de proteção. 🟡 MÉDIO                                                                                                                                                                      |
| BENF-11 | Todos os valores são truncados (não arredondados) para 2 casas decimais.                                                                              | Ubiquitous            | [#L232-L233](legado-sifap/natural-programs/CALCBENF.NSN#L232), [#L272-L273](legado-sifap/natural-programs/CALCBENF.NSN#L272)                        | **Confirmada** | RN-014. 🟡 MÉDIO                                                                                                                                                                                |
| BENF-12 | O próprio CALCBENF aplica um desconto **simplificado** de 3% quando bruto > 500 (subrotina `CALC-DESCONTOS`), em vez do cálculo completo do CALCDSCT. | Ubiquitous            | subrotina `CALC-DESCONTOS` chamada em [#L263](legado-sifap/natural-programs/CALCBENF.NSN#L263)                                                      | **Mistério**   | <!-- mystery: DUPLICAÇÃO/divergência — comentário diz "VER CALCDSCT P/ COMPLETO"; qual desconto prevalece no pagamento gravado? --> 🟠 ALTO                                                     |

## Regras de CALCCORR.NSN

| #      | Declaração da Regra                                                                                                                                           | Candidato EARS        | Fonte                                                                                                                                                          | Classificação | Notas                                                                                                                           |
| ------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------- | ------------------------------------------------------------------------------------------------------------------------------- |
| CORR-1 | Correção retroativa = `VLR-BRUTO × índice IPCA acumulado` do período (produto de `(1 + ipca_mês)`).                                                           | Event-driven          | laço [CALCCORR.NSN#L128](legado-sifap/natural-programs/CALCCORR.NSN#L128); `CALC-INDICE-ACUM` em [#L149](legado-sifap/natural-programs/CALCCORR.NSN#L149)      | **Inferida**  | RN-019/020 falam de reajuste anual; correção retroativa por IPCA não documentada. 🟠 ALTO                                       |
| CORR-2 | Só corrige registros ainda não corrigidos (`IND-CORRIGIDO ≠ 'S'`) e apenas quando a diferença é positiva (nunca reduz o valor).                               | State-driven/Unwanted | filtro de período/flag antes de [#L149](legado-sifap/natural-programs/CALCCORR.NSN#L149); `UPDATE` em [#L162](legado-sifap/natural-programs/CALCCORR.NSN#L162) | **Inferida**  | Idempotência + piso. 🟠 ALTO                                                                                                    |
| CORR-3 | Período inválido (`COMP-INI > COMP-FIM`) é rejeitado.                                                                                                         | Unwanted              | [#L118-L121](legado-sifap/natural-programs/CALCCORR.NSN#L118)                                                                                                  | **Inferida**  | Validação de entrada. 🟡 MÉDIO                                                                                                  |
| CORR-4 | A tabela IPCA só está carregada para 2010–2012; competências fora desse intervalo não encontram índice e ficam com acumulado 1,0 (correção zero, silenciosa). | Unwanted              | carga [#L55-L95](legado-sifap/natural-programs/CALCCORR.NSN#L55); busca em `CALC-INDICE-ACUM`                                                                  | **Mistério**  | <!-- mystery: comentário diz "ULTIMA CARGA: 2014" mas só há 2010-2012; correções de 2013+ retornam zero sem erro --> 🔴 CRÍTICO |
| CORR-5 | Bloco "Plano Verão" (1989–1991) com multiplicadores 2,7500 e 1,4289 está comentado/inativo no código.                                                         | — (código morto)      | [#L97-L110](legado-sifap/natural-programs/CALCCORR.NSN#L97)                                                                                                    | **Mistério**  | <!-- mystery: código histórico desativado, magic numbers sem explicação; manter para rastreio --> ⚪ BAIXO                      |

> **Encaminhar para `mysteries-found.md`:** DSCT-7, DSCT-8, BENF-1, BENF-4, BENF-8, BENF-9, BENF-12, CORR-4, CORR-5 (e a divergência de alíquotas em DSCT-2).

---

# Extração por Programa (demais pares · Cadastro, Validação, Batch, Consulta, Relatório)

> Segundo lote: leitura completa dos 12 programas restantes. **Achado-chave: o "FATOR-K" foi localizado** (CADPROG) — resolve parcialmente MYS-001.

## Regras de CADBENEF.NSN

| #      | Declaração da Regra                                                                               | Candidato EARS | Fonte                                                                                | Classificação  | Notas                                                                                                                                                                                                       |
| ------ | ------------------------------------------------------------------------------------------------- | -------------- | ------------------------------------------------------------------------------------ | -------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| CADB-1 | CPF é validado por dígito verificador (módulo 11); CPF inválido bloqueia a gravação.              | Unwanted       | `VALIDA-CPF` em [CADBENEF.NSN#L112](legado-sifap/natural-programs/CADBENEF.NSN#L112) | **Confirmada** | RN-001. 🟠 ALTO                                                                                                                                                                                             |
| CADB-2 | Na inclusão (`I`), CPF já existente é rejeitado; na alteração (`A`), CPF inexistente é rejeitado. | Unwanted       | [#L150-L163](legado-sifap/natural-programs/CADBENEF.NSN#L150)                        | **Confirmada** | RN-002. 🟠 ALTO                                                                                                                                                                                             |
| CADB-3 | Status inicial de beneficiário incluído é `'A'` (ativo).                                          | Event-driven   | [#L177-L180](legado-sifap/natural-programs/CADBENEF.NSN#L177)                        | **Inferida**   | 🟡 MÉDIO                                                                                                                                                                                                    |
| CADB-4 | Beneficiário com idade > 75 anos recebe status `'S'` automaticamente na gravação.                 | Event-driven   | [#L182-L185](legado-sifap/natural-programs/CADBENEF.NSN#L182)                        | **Mistério**   | <!-- mystery: comentário diz "AJUSTE STATUS IDOSO" e cabeçalho "AJUSTE STATUS IDOSO" (2011); status 'S'=SUSPENSO faz idoso >75 virar suspenso e perder elegibilidade (VALELEG). Intencional? --> 🔴 CRÍTICO |
| CADB-5 | Campos obrigatórios: CPF, nome, data de nascimento, sexo (M/F); ausência bloqueia.                | Unwanted       | [#L104-L140](legado-sifap/natural-programs/CADBENEF.NSN#L104)                        | **Inferida**   | Validação de entrada. 🟡 MÉDIO                                                                                                                                                                              |

## Regras de CADDEPEND.NSN

| #      | Declaração da Regra                                                                                       | Candidato EARS | Fonte                                                                    | Classificação | Notas                                                                                                            |
| ------ | --------------------------------------------------------------------------------------------------------- | -------------- | ------------------------------------------------------------------------ | ------------- | ---------------------------------------------------------------------------------------------------------------- |
| CADD-1 | O limite de dependentes é **5** (`IF #NUM-DEP > 5` interrompe a inclusão).                                | Unwanted       | [CADDEPEND.NSN#L62-L65](legado-sifap/natural-programs/CADDEPEND.NSN#L62) | **Mistério**  | <!-- mystery: doc RN-004 e Manual 2008 dizem máximo 3; código impõe 5. Confirma o indício de mudança --> 🟠 ALTO |
| CADD-2 | Parentesco aceito: `FI` (filho), `CO` (cônjuge), `IR` (irmão), `OU` (outro); valor diferente é rejeitado. | Unwanted       | [#L84-L88](legado-sifap/natural-programs/CADDEPEND.NSN#L84)              | **Inferida**  | 🟡 MÉDIO                                                                                                         |
| CADD-3 | Dependente com CPF já cadastrado no grupo PE do titular é rejeitado (duplicidade).                        | Unwanted       | [#L102-L110](legado-sifap/natural-programs/CADDEPEND.NSN#L102)           | **Inferida**  | 🟡 MÉDIO                                                                                                         |
| CADD-4 | Titular com status `'C'` (cancelado) ou `'D'` (desligado) não permite inclusão de dependentes.            | State-driven   | [#L52-L55](legado-sifap/natural-programs/CADDEPEND.NSN#L52)              | **Inferida**  | 🟠 ALTO                                                                                                          |

## Regras de CADPROG.NSN

| #      | Declaração da Regra                                                                                                         | Candidato EARS | Fonte                                                                | Classificação | Notas                                                                                                                                                                                                                      |
| ------ | --------------------------------------------------------------------------------------------------------------------------- | -------------- | -------------------------------------------------------------------- | ------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| CADP-1 | **FATOR-K encontrado:** o valor-base do programa é gravado já ajustado por `VLR-BASE × (1,00 + FATOR-REAJUSTE × 0,347215)`. | Ubiquitous     | [CADPROG.NSN#L95-L97](legado-sifap/natural-programs/CADPROG.NSN#L95) | **Mistério**  | <!-- mystery: magic number 0,347215 ("FATOR-K" citado na doc seção 6 e nunca explicado). É aplicado no CADASTRO do programa, antes do cálculo do benefício — efeito composto com FATOR-REAJUSTE em CALCBENF --> 🔴 CRÍTICO |
| CADP-2 | Programa tem tipo `A` (assistencial), `P` (previdenciário) ou `T` (trabalho); status inicial `'A'`.                         | Event-driven   | [#L99-L107](legado-sifap/natural-programs/CADPROG.NSN#L99)           | **Inferida**  | 🟡 MÉDIO                                                                                                                                                                                                                   |
| CADP-3 | Código de programa já existente é rejeitado na inclusão.                                                                    | Unwanted       | [#L77-L85](legado-sifap/natural-programs/CADPROG.NSN#L77)            | **Inferida**  | 🟡 MÉDIO                                                                                                                                                                                                                   |

## Regras de VALELEG.NSN

| #      | Declaração da Regra                                                                                                | Candidato EARS | Fonte                                                                   | Classificação  | Notas                                                                                                                                                                |
| ------ | ------------------------------------------------------------------------------------------------------------------ | -------------- | ----------------------------------------------------------------------- | -------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| VELE-1 | **Bypass região 99:** beneficiário com `COD-REGIAO = 99` é declarado elegível e toda validação posterior é pulada. | Unwanted       | [VALELEG.NSN#L143-L148](legado-sifap/natural-programs/VALELEG.NSN#L143) | **Mistério**   | <!-- mystery: comentário disfarça como "INTERNACIONAL/DIPLOMATICO" mas alteração de 2013 foi "INC REGIAO 99"; ignora status, idade, renda, documentos --> 🔴 CRÍTICO |
| VELE-2 | Inelegível se status ≠ `'A'`: `'S'` suspenso, `'C'/'D'` cancelado/desligado, `'I'` inativo (cada um com motivo).   | State-driven   | [#L155-L178](legado-sifap/natural-programs/VALELEG.NSN#L155)            | **Confirmada** | Doc §4.2. 🟠 ALTO                                                                                                                                                    |
| VELE-3 | Idade fora de `[IDADE-MIN, IDADE-MAX]` do programa torna inelegível.                                               | State-driven   | [#L183-L197](legado-sifap/natural-programs/VALELEG.NSN#L183)            | **Inferida**   | 🟠 ALTO                                                                                                                                                              |
| VELE-4 | Renda familiar acima de `RENDA-MAX` do programa torna inelegível.                                                  | State-driven   | [#L202-L209](legado-sifap/natural-programs/VALELEG.NSN#L202)            | **Confirmada** | Doc §4.2. 🟠 ALTO                                                                                                                                                    |
| VELE-5 | Por tipo: `A` exige renda ≤600 (ou ter dependentes) + documentos OK; `P` exige idade ≥60; `T` exige idade 16–65.   | State-driven   | [#L214-L240](legado-sifap/natural-programs/VALELEG.NSN#L214)            | **Inferida**   | Regras por tipo de programa. 🟠 ALTO                                                                                                                                 |

## Regras de VALBENEF.NSN / VALDOCS.NSN

| #      | Declaração da Regra                                                                                                            | Candidato EARS | Fonte                                                                                                                                                                                    | Classificação  | Notas                                                                                                       |
| ------ | ------------------------------------------------------------------------------------------------------------------------------ | -------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------- | ----------------------------------------------------------------------------------------------------------- |
| VALB-1 | Valida CPF (mód. 11, rejeita todos-dígitos-iguais), data de nascimento (dias por mês, fev=29) e nome (exige nome + sobrenome). | Unwanted       | [VALBENEF.NSN#L115](legado-sifap/natural-programs/VALBENEF.NSN#L115), [#L125](legado-sifap/natural-programs/VALBENEF.NSN#L125), [#L135](legado-sifap/natural-programs/VALBENEF.NSN#L135) | **Confirmada** | RN-001. 🟠 ALTO                                                                                             |
| VALB-2 | UF deve constar na tabela de 27 siglas válidas.                                                                                | Unwanted       | tabela [#L66-L92](legado-sifap/natural-programs/VALBENEF.NSN#L66)                                                                                                                        | **Inferida**   | 🟡 MÉDIO                                                                                                    |
| VALD-1 | Valida CPF e RG (RG deve ter ≥ 5 caracteres).                                                                                  | Unwanted       | [VALDOCS.NSN#L68](legado-sifap/natural-programs/VALDOCS.NSN#L68), `VALIDA-RG` [#L78](legado-sifap/natural-programs/VALDOCS.NSN#L78)                                                      | **Inferida**   | 🟡 MÉDIO                                                                                                    |
| VALD-2 | Documentos com prefixo na lista especial (`000,001,002,010,011,099,100,999`) recebem tratamento `CHECK-DOC-ESPECIAL`.          | Optional       | [VALDOCS.NSN#L48-L57](legado-sifap/natural-programs/VALDOCS.NSN#L48), `CHECK-DOC-ESPECIAL` [#L88](legado-sifap/natural-programs/VALDOCS.NSN#L88)                                         | **Mistério**   | <!-- mystery: lista de prefixos mágicos sem documentação; '999' e '000' parecem bypass de teste --> 🟠 ALTO |

## Regras de BATCHPGT.NSN

| #      | Declaração da Regra                                                                                                                         | Candidato EARS | Fonte                                                                     | Classificação  | Notas                                                                                                                                         |
| ------ | ------------------------------------------------------------------------------------------------------------------------------------------- | -------------- | ------------------------------------------------------------------------- | -------------- | --------------------------------------------------------------------------------------------------------------------------------------------- |
| BPGT-1 | Processa só beneficiários com status `'A'`; ignora os demais, duplicatas de CPF e quem já tem pagamento na competência.                     | State-driven   | [BATCHPGT.NSN#L189-L213](legado-sifap/natural-programs/BATCHPGT.NSN#L189) | **Confirmada** | Doc §5.1. 🟠 ALTO                                                                                                                             |
| BPGT-2 | O pagamento gerado recebe status `'G'` (gerado), **não** `'P'` (pendente como na doc).                                                      | Event-driven   | [#L330-L336](legado-sifap/natural-programs/BATCHPGT.NSN#L330)             | **Mistério**   | <!-- mystery: doc §5.1 diz status 'P' (pendente); código grava 'G' — divergência de máquina de estados --> 🟠 ALTO                            |
| BPGT-3 | O cálculo do benefício (fatores regional/familiar/renda/idade, 13º, abono) é **reimplementado** dentro do batch, em vez de chamar CALCBENF. | Ubiquitous     | [#L240-L305](legado-sifap/natural-programs/BATCHPGT.NSN#L240)             | **Mistério**   | <!-- mystery: DUPLICAÇÃO da lógica de CALCBENF (sem CALLNAT). Divergências entre os dois cálculos não são detectadas --> 🔴 CRÍTICO           |
| BPGT-4 | Aplica o mesmo desconto simplificado de 3% (>500) do CALCBENF, não o cálculo completo do CALCDSCT.                                          | Ubiquitous     | [#L307-L312](legado-sifap/natural-programs/BATCHPGT.NSN#L307)             | **Mistério**   | <!-- mystery: a folha mensal NÃO usa CALCDSCT (teto 30%, judicial, contribuição). Descontos reais ficam de fora do batch --> 🔴 CRÍTICO       |
| BPGT-5 | Leitura em ordem por CPF (`READ BENEFICIARIO-V BY CPF`); comentário afirma que sistemas downstream dependem dessa ordem.                    | Ubiquitous     | [#L177-L182](legado-sifap/natural-programs/BATCHPGT.NSN#L177)             | **Mistério**   | <!-- mystery: doc §5.1 diz "ordenação alfabética por nome"; código ordena por CPF. Divergência com acumuladores de control-break --> 🟡 MÉDIO |

## Regras de CONSBENF.NSN / RELAUDIT.NSN / RELPGT.NSN / BATCHCON.NSN / BATCHREL.NSN

| #      | Declaração da Regra                                                                                              | Candidato EARS | Fonte                                                                                                                                                                                    | Classificação | Notas                                                                                                                                         |
| ------ | ---------------------------------------------------------------------------------------------------------------- | -------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------- | --------------------------------------------------------------------------------------------------------------------------------------------- |
| CONS-1 | A consulta mascara o CPF antes de exibir (proteção de dado sensível) e mostra os últimos 12 pagamentos.          | Ubiquitous     | `MASCARA-CPF` [CONSBENF.NSN#L107](legado-sifap/natural-programs/CONSBENF.NSN#L107); limite 12 [#L160-L166](legado-sifap/natural-programs/CONSBENF.NSN#L160)                              | **Inferida**  | Boa prática de privacidade. 🟡 MÉDIO                                                                                                          |
| CONS-2 | Busca por CPF (`C`) ou NIS (`N`); default `C`.                                                                   | Event-driven   | [#L80-L99](legado-sifap/natural-programs/CONSBENF.NSN#L80)                                                                                                                               | **Inferida**  | 🟢 BAIXO                                                                                                                                      |
| RAUD-1 | O relatório de auditoria **omite** ações `'EX'` (exclusões) da exibição, contando-as apenas como filtradas.      | Unwanted       | [RELAUDIT.NSN#L101-L106](legado-sifap/natural-programs/RELAUDIT.NSN#L101)                                                                                                                | **Mistério**  | <!-- mystery: auditoria que esconde exclusões; o próprio DDM AUDITORIA alerta sobre isso. Risco de compliance (IN-TCU 63/2010) --> 🔴 CRÍTICO |
| RAUD-2 | Período default: de 19970101 até hoje, se não informado.                                                         | Ubiquitous     | [#L84-L92](legado-sifap/natural-programs/RELAUDIT.NSN#L84)                                                                                                                               | **Inferida**  | 🟢 BAIXO                                                                                                                                      |
| RPGT-1 | Relatório de pagamentos lê por competência no intervalo e cruza com beneficiário.                                | Event-driven   | [RELPGT.NSN#L82](legado-sifap/natural-programs/RELPGT.NSN#L82), [#L104](legado-sifap/natural-programs/RELPGT.NSN#L104)                                                                   | **Inferida**  | Layout aceito pelo TCU desde 2003 (não alterar). 🟠 ALTO                                                                                      |
| BCON-1 | Concilia pagamentos com o retorno CNAB (WORK FILE 1); divergências geram auditoria via `GRAVA-AUDITORIA-DIVERG`. | Event-driven   | [BATCHCON.NSN#L106](legado-sifap/natural-programs/BATCHCON.NSN#L106), [#L167](legado-sifap/natural-programs/BATCHCON.NSN#L167), [#L249](legado-sifap/natural-programs/BATCHCON.NSN#L249) | **Inferida**  | 🟠 ALTO                                                                                                                                       |
| BREL-1 | Relatório batch totaliza pagamentos por competência cruzando com beneficiário.                                   | Event-driven   | [BATCHREL.NSN#L105](legado-sifap/natural-programs/BATCHREL.NSN#L105), [#L112](legado-sifap/natural-programs/BATCHREL.NSN#L112)                                                           | **Inferida**  | 🟢 BAIXO                                                                                                                                      |

> **Novos mistérios para `mysteries-found.md`:** CADB-4 (status idoso >75), CADD-1 (limite 5 dep — resolve MYS-006), CADP-1 (FATOR-K — resolve MYS-001), VELE-1 (região 99 — resolve MYS-005), VALD-2 (prefixos especiais), BPGT-2/3/4/5 (status G, dupla implementação, sem CALCDSCT, ordem CPF), RAUD-1 (auditoria esconde exclusões).

---

## Resumo Estatístico

> Cobertura: **15/15 programas** lidos em profundidade.

- Total de regras encontradas: **52** (Cálculo 25 · Cadastro 12 · Validação 5 · Batch 7 · Consulta/Relatório 3)
- Regras críticas: **11** (DSCT-1, DSCT-2, DSCT-7, BENF-1, CORR-4, CADB-4, CADP-1, VELE-1, BPGT-3, BPGT-4, RAUD-1)
- Regras com duplicação: **3** (BENF-12 / BPGT-4 desconto 3%; BPGT-3 reimplementa CALCBENF)
- Regras sem documentação (escondidas / mistério): **~18** — incluindo os achados que resolvem mistérios abertos: FATOR-K (CADP-1), limite 5 dep (CADD-1), região 99 (VELE-1), auditoria esconde EX (RAUD-1)

---

### Continuar a leitura

<table width="100%">
<tr>
<td width="50%" valign="top" align="left">
<sub><strong>← ANTERIOR</strong></sub><br/>
<a href="GUIDE.md"><strong>GUIDE do Estágio 1</strong></a><br/>
<sub>Passo a passo do estágio.</sub>
</td>
<td width="50%" valign="top" align="right">
<sub><strong>PRÓXIMO →</strong></sub><br/>
<a href="dependency-map.md"><strong>dependency-map.md</strong></a><br/>
<sub>Mapa de quem chama quem.</sub>
</td>
</tr>
</table>

<sub>↑ <a href="README.md">Voltar ao Kit PT-BR</a></sub>
