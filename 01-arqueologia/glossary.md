<!-- markdownlint-disable MD013 MD025 MD026 MD028 MD029 MD034 MD040 MD051 MD060 -->

# Glossário do SIFAP Legado

![ESTÁGIO 01 Arqueologia](https://img.shields.io/badge/ESTÁGIO-01%20Arqueologia-F25022?style=for-the-badge) ![TIPO Worksheet](https://img.shields.io/badge/TIPO-Worksheet-1A1A1A?style=for-the-badge) ![PREENCHA Durante S1](https://img.shields.io/badge/PREENCHA-Durante%20S1-737373?style=for-the-badge)

> 🗺 **Você está aqui:** [Kit PT-BR](../README.md) → [Estágio 1](README.md) → **glossary**

> **Para quem é isto?** Este é um **artefato preenchido pelo time** durante o Estágio 1 (Arqueologia).
>
> **O que você terá ao final do estágio:**
>
> 1. Este documento totalmente preenchido com os dados reais do legado SIFAP
> 2. Rastreabilidade para `01-arqueologia/legado-sifap/` (programas `.NSN` e DDMs)
> 3. Base de evidência usada nas EARS do Estágio 2 (`source_legacy:`)
>
> 📘 **Guia passo a passo:** [`GUIDE.md`](GUIDE.md).

> Preencha esta tabela com todos os termos, abreviações e siglas encontrados no código Natural/Adabas.
> **Meta: no mínimo 30 termos.**

## Por que isso importa

Sistemas legados têm vocabulário próprio que ninguém documenta em lugar nenhum — só está no nome das variáveis. Se o time do Estágio 2 não souber o que `DSCT`, `BENF`, `PE` ou `CTC` significam, vai escrever uma spec sobre o que ele _acha_ que isso significa. Glossário é o que evita esse desencontro.

## Como preencher

- **Termo**: a abreviação ou sigla exatamente como aparece no código
- **Expansão**: o significado completo do termo
- **Programa**: em qual arquivo `.NSN` ou `.ddm` o termo foi encontrado
- **Contexto**: breve explicação de como/onde o termo é usado

## Dica de extração

Prompt útil no Copilot Chat (cole o conteúdo de 2–3 arquivos `.NSN` no chat antes):

> _"Liste todas as abreviações e siglas usadas neste código Natural. Para cada uma, sugira a expansão e marque com 'CONFIRMADO' ou 'HIPÓTESE'."_

## Termos encontrados

| #   | Termo             | Expansão                                   | Programa                         | Contexto                                                                      |
| --- | ----------------- | ------------------------------------------ | -------------------------------- | ----------------------------------------------------------------------------- |
| 1   | `BENF`            | Beneficiário / Benefício                   | `CALCBENF.NSN`, `VALBENEF.NSN`   | Pessoa que recebe o benefício social; raiz das entidades do domínio.          |
| 2   | `DSCT`            | Desconto                                   | `CALCDSCT.NSN`, `PAGAMENTO`      | Dedução sobre o valor bruto. Tipos: `J`,`P`,`I`,`S`,`A`,`C`.                  |
| 3   | `CORR`            | Correção (monetária)                       | `CALCCORR.NSN`                   | Rec(álculo retroativo de pagamentos por índice IPCA.                          |
| 4   | `PGT` / `PGTO`    | Pagamento                                  | `BATCHPGT.NSN`, `RELPGT.NSN`     | Registro de crédito mensal no DDM PAGAMENTO.                                  |
| 5   | `CAD`             | Cadastro                                   | `CADBENEF.NSN`, `CADPROG.NSN`    | Prefixo dos programas de manutenção (inclusão/alteração).                     |
| 6   | `VAL`             | Validação                                  | `VALBENEF.NSN`, `VALELEG.NSN`    | Prefixo dos programas de validação de dados/elegibilidade.                    |
| 7   | `REL`             | Relatório                                  | `RELPGT.NSN`, `RELAUDIT.NSN`     | Prefixo dos programas de relatório.                                           |
| 8   | `ELEG`            | Elegibilidade                              | `VALELEG.NSN`                    | Verifica se o beneficiário atende aos requisitos do programa.                 |
| 9   | `DEPEND`          | Dependente                                 | `CADDEPEND.NSN`                  | Pessoa vinculada ao titular; armazenada em grupo PE.                          |
| 10  | `PROG`            | Programa Social                            | `CADPROG.NSN`, `PROGRAMA-SOCIAL` | Programa de benefício com tipo, valor-base e regras.                          |
| 11  | `AUDIT`           | Auditoria                                  | `RELAUDIT.NSN`, `AUDITORIA`      | Trilha de ações e alterações do sistema.                                      |
| 12  | `CON`             | Conciliação                                | `BATCHCON.NSN`                   | Reconciliação de pagamentos com retorno bancário/SIAFI.                       |
| 13  | `VLR-BRUTO`       | Valor Bruto                                | `CALCBENF.NSN`, `CALCDSCT.NSN`   | Valor do benefício antes dos descontos.                                       |
| 14  | `VLR-LIQUIDO`     | Valor Líquido                              | `CALCBENF.NSN`                   | Bruto menos descontos; nunca negativo (piso 0).                               |
| 15  | `FATOR-REG`       | Fator Regional                             | `CALCBENF.NSN`, `BATCHPGT.NSN`   | Multiplicador por UF (tabela de 27); Nordeste ~1,3–1,4.                       |
| 16  | `FATOR-FAM`       | Fator Familiar                             | `CALCBENF.NSN`                   | Multiplicador por número de dependentes.                                      |
| 17  | `FATOR-RND`       | Fator de Renda                             | `CALCBENF.NSN`                   | Multiplicador por faixa de renda familiar.                                    |
| 18  | `FATOR-IDADE`     | Fator Idade                                | `CALCBENF.NSN`                   | Multiplicador por faixa etária (≥65=1,15 … <18=1,05).                         |
| 19  | `FATOR-K`         | Fator de ajuste do valor-base              | `CADPROG.NSN`                    | `1,00 + FATOR-REAJUSTE × 0,347215`; aplicado no cadastro do programa.         |
| 20  | `FATOR-REAJUSTE`  | Fator de Reajuste                          | `CADPROG.NSN`, `CALCBENF.NSN`    | Percentual de reajuste do programa aplicado ao cálculo.                       |
| 21  | `COMPETENCIA`     | Competência (AAAAMM)                       | `BATCHPGT.NSN`, `RELPGT.NSN`     | Mês/ano de referência do pagamento.                                           |
| 22  | `NIS`             | Número de Inscrição Social                 | `CONSBENF.NSN`, `BENEFICIARIO`   | Identificador social alternativo ao CPF na busca.                             |
| 23  | `CPF`             | Cadastro de Pessoa Física                  | `CADBENEF.NSN`, `VALDOCS.NSN`    | Chave do beneficiário; validado por módulo 11.                                |
| 24  | `PE`              | Periodic Group (grupo periódico Adabas)    | `CADDEPEND.NSN`, `AUDITORIA`     | Conjunto repetitivo de campos (ex.: dependentes, descontos).                  |
| 25  | `MU`              | Multiple-value field (campo multivalorado) | `AUDITORIA.ddm`                  | Array de valores num mesmo registro Adabas.                                   |
| 26  | `DE`              | Descriptor (descritor / índice)            | DDMs                             | Campo indexado usado em FIND/READ LOGICAL.                                    |
| 27  | `FNR`             | File Number (número do arquivo Adabas)     | DDMs                             | 150=BENEFICIARIO, 151=PROGRAMA-SOCIAL, 152=PAGAMENTO, 153=AUDITORIA.          |
| 28  | `IPCA`            | Índice de preços (correção)                | `CALCCORR.NSN`                   | Tabela mensal de índices (carregada só 2010–2012).                            |
| 29  | `CNAB`            | Padrão de arquivo bancário                 | `BATCHCON.NSN`                   | Layout de remessa/retorno (WORK FILE 1).                                      |
| 30  | `TIPO-PGTO`       | Tipo de Pagamento                          | `CALCBENF.NSN`, `BATCHPGT.NSN`   | `N`=normal, `D`=décimo (dezembro), `T`=terceiro.                              |
| 31  | `STATUS` (benef.) | Situação cadastral                         | `VALELEG.NSN`, `CONSBENF.NSN`    | `A`=ativo, `S`=suspenso, `C`=cancelado, `I`=inativo, `D`=desligado.           |
| 32  | `STATUS-PGTO`     | Status do pagamento                        | `BATCHPGT.NSN`                   | `G`=gerado (código) vs `P`=pendente (doc).                                    |
| 33  | `TIPO` (programa) | Tipo de programa social                    | `CADPROG.NSN`, `VALELEG.NSN`     | `A`=assistencial, `P`=previdenciário, `T`=trabalho.                           |
| 34  | `PARENTESCO`      | Grau de parentesco do dependente           | `CADDEPEND.NSN`                  | `FI`=filho, `CO`=cônjuge, `IR`=irmão, `OU`=outro.                             |
| 35  | `ABONO`           | Abono natalino                             | `CALCBENF.NSN`                   | +15% do benefício em dezembro para programas tipo `A`.                        |
| 36  | `REGIAO 99`       | Região especial (bypass)                   | `VALELEG.NSN`                    | Pula toda a validação de elegibilidade; rotulada "internacional/diplomático". |
| 37  | `DV`              | Dígito Verificador                         | `CADBENEF.NSN`, `VALDOCS.NSN`    | Dígitos de controle do CPF (algoritmo módulo 11).                             |
| 38  | `COD-ELEG`        | Código de elegibilidade                    | `VALELEG.NSN`, `CADPROG.NSN`     | Regra específica de elegibilidade por programa (ex.: prefixo `R`=exige NIS).  |

## Exemplo de linha bem preenchida

| #   | Termo  | Expansão | Programa                        | Contexto                                                                                                         |
| --- | ------ | -------- | ------------------------------- | ---------------------------------------------------------------------------------------------------------------- |
| 1   | `DSCT` | Desconto | `CALCDSCT.NSN`, `PAGAMENTO.ddm` | Tipo de dedução aplicada sobre valor bruto do pagamento. Tipos: 'J' (judicial), 'I' (imposto), 'T' (trabalhista) |

## Observações

- Anote aqui qualquer padrão de nomenclatura que o time identificou:
  - Prefixos de programa: `CAD`=cadastro, `CALC`=cálculo, `VAL`=validação, `REL`=relatório, `BATCH`=batch, `CONS`=consulta.
  - Prefixos de campo DDM: `BN-`=beneficiário, `PS-`=programa social, `PG-`=pagamento, `AU-`=auditoria.
  - Sufixos de campo: `VL`=valor, `DT`=data, `NM`=nome, `NR`=número, `CD`=código, `QT`=quantidade, `IN`=indicador.
- Convensões de prefixo/sufixo encontradas: variáveis de trabalho usam `#`; views Adabas usam sufixo `-V` (ex.: `BENEFICIARIO-V`).
- Termos ambíguos que precisam de validação com especialista:
  - `FATOR-K` (constante 0,347215 sem origem documentada — ver MYS-001).
  - `REGIAO 99` (bypass de elegibilidade — ver MYS-005).
  - `STATUS 'S'` (suspenso) aplicado automaticamente a idosos >75 (ver MYS-016).
  - Códigos de tipo de desconto: letras no código (`J/P/I/S/A/C`) vs números na doc (`01–05`) — ver MYS-012.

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
<a href="business-rules-catalog.md"><strong>business-rules-catalog.md</strong></a><br/>
<sub>Catálogo de regras.</sub>
</td>
</tr>
</table>

<sub>↑ <a href="README.md">Voltar ao Kit PT-BR</a></sub>
