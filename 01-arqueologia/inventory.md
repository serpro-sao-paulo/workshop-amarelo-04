<!-- markdownlint-disable MD013 MD025 MD026 MD028 MD029 MD034 MD040 MD051 MD060 -->

# Inventário Legado — [Nome da Equipe]

**Data:** 2026-06-10
**Caminho escaneado:** `01-arqueologia/legado-sifap/`
**Passada:** 1ª passada (reconhecimento top-down). Esta é a primeira varredura — somente nomes de arquivos e estrutura de pastas, sem abrir o conteúdo de nenhum programa. **Será revisada** conforme a equipe ler arquivos individuais e rastrear dependências.

> ⚠️ Nada aqui foi obtido lendo o interior dos programas. Hipóteses baseiam-se apenas em convenções genéricas de Natural/Adabas e na estrutura de pastas. Para extrair regras, use `/extract-business-rules`; para dependências, `/map-dependencies`.

## Estrutura de Pastas

```
01-arqueologia/legado-sifap/
├── README.md
├── natural-programs/
│   └── (15 arquivos .NSN + README.md)
├── adabas-ddms/
│   └── (4 arquivos .ddm + README.md)
├── legacy-docs/
│   └── (3 documentos em .md + 3 em .docx + README.md)
└── demo/
    └── sifap-terminal.html
```

**Total de diretórios escaneados:** 5 (a raiz `legado-sifap/` + 4 subdiretórios: `natural-programs/`, `adabas-ddms/`, `legacy-docs/`, `demo/`).

> Verificação sugerida por uma segunda pessoa da equipe:
> `find 01-arqueologia/legado-sifap -type d | wc -l` (esperado: 5)
> `find 01-arqueologia/legado-sifap -type f | wc -l` (esperado: 30)

## Contagem de Arquivos por Tipo

| Extensão  | Contagem | Finalidade provável                                                      |
| --------- | -------- | ------------------------------------------------------------------------ |
| `.NSN`    | 15       | Programa-fonte Natural (Natural Source) — código de negócio do mainframe |
| `.ddm`    | 4        | Data Definition Module — definição lógica de arquivo Adabas              |
| `.md`     | 7        | Markdown — 4 READMEs de navegação + 3 documentos legados convertidos     |
| `.docx`   | 3        | Documento Word — formato original da documentação legada (binário)       |
| `.html`   | 1        | Página HTML — demo interativa de terminal (não é código do sistema)      |
| **Total** | **30**   |                                                                          |

> Verificação por extensão (ex.): `find 01-arqueologia/legado-sifap -name '*.NSN' | wc -l` (esperado: 15)

## Padrões de Convenção de Nomes

Agrupando os 15 arquivos `.NSN` pelo prefixo (caracteres antes do primeiro delimitador semântico). Apenas padrões com 2+ arquivos:

| Prefixo  | Contagem | Hipótese (conhecimento genérico de Natural)                                             |
| -------- | -------- | --------------------------------------------------------------------------------------- |
| `BATCH-` | 3        | Programas batch / entry points de processamento agendado (`BATCHCON/PGT/REL`)           |
| `CAD-`   | 3        | Programas de cadastro / CRUD de entidades (`CADBENEF/DEPEND/PROG`)                      |
| `CALC-`  | 3        | Rotinas de cálculo — possíveis subprogramas chamados via CALLNAT (`CALCBENF/CORR/DSCT`) |
| `VAL-`   | 3        | Rotinas de validação — possíveis subprogramas reutilizáveis (`VALBENEF/DOCS/ELEG`)      |
| `REL-`   | 2        | Programas de relatório / saída formatada (`RELAUDIT/PGT`)                               |
| `CONS-`  | 1        | Consulta interativa — **padrão ocorre só uma vez**; ver Itens Incomuns                  |

> Os 4 DDMs (`BENEFICIARIO`, `PAGAMENTO`, `PROGRAMA-SOCIAL`, `AUDITORIA`) não compartilham prefixo — são nomes de entidade por extenso, não codificados. Hipótese: nomenclatura por domínio, não por função.

## Itens Incomuns (Top 3)

| #   | Caminho do Arquivo                                            | O Que o Torna Incomum                                                                                                      | Investigação Sugerida                                                                                           |
| --- | ------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------- |
| 1   | `01-arqueologia/legado-sifap/demo/sifap-terminal.html`        | Única extensão `.html` no repositório, único arquivo da pasta `demo/` e aparentemente o maior arquivo isolado por tamanho. | Confirmar que é apenas material de demonstração (não código do sistema) antes de incluí-lo na ordem de leitura. |
| 2   | `01-arqueologia/legado-sifap/natural-programs/CONSBENF.NSN`   | Prefixo `CONS-` ocorre uma única vez entre os 15 programas — singleton de nomenclatura sem par no mesmo módulo.            | Verificar se é o único programa de consulta online ou se há outros consumidores não óbvios via CALLNAT.         |
| 3   | `01-arqueologia/legado-sifap/adabas-ddms/PROGRAMA-SOCIAL.ddm` | Único DDM com nome composto/hifenizado; os demais (`BENEFICIARIO`, `PAGAMENTO`, `AUDITORIA`) são token único.              | Inspecionar campos `MU`/`PE` esperados (faixas de valores) ao mapear para PostgreSQL — pode gerar tabela filha. |

## Ordem de Leitura Proposta

> **Hipótese inicial.** A ordem real mudará quando a equipe começar a rastrear dependências (CALLNAT) e descobrir quem chama quem.

1. **DDMs primeiro (dados antes do código)** — entender a estrutura antes da lógica:
   `BENEFICIARIO.ddm` → `PROGRAMA-SOCIAL.ddm` → `PAGAMENTO.ddm` → `AUDITORIA.ddm`.
2. **Entry points batch** — os batches tendem a orquestrar o fluxo de negócio inteiro:
   `BATCHPGT.NSN` → `BATCHCON.NSN` → `BATCHREL.NSN`.
   _Justificativa:_ o prefixo `BATCH-` sugere processamento agendado de ponta a ponta; bons candidatos a "raiz" do grafo de chamadas.
3. **Programas mais conectados (prováveis subprogramas)** — nomes `CALC-` e `VAL-` lembram rotinas utilitárias reutilizáveis, candidatas a serem alvo de CALLNAT a partir de batch e cadastro:
   `VALBENEF.NSN`, `VALELEG.NSN`, `VALDOCS.NSN`, `CALCBENF.NSN`, `CALCCORR.NSN`, `CALCDSCT.NSN`.
4. **Cadastro / CRUD** — entidades de domínio:
   `CADBENEF.NSN`, `CADDEPEND.NSN`, `CADPROG.NSN`.
5. **Consulta e relatório (o que o usuário vê)** — por último:
   `CONSBENF.NSN`, `RELPGT.NSN`, `RELAUDIT.NSN`.

---

**Lembrete de Definição de Pronto:** Inventário existe · contagens verificáveis com `find` · 5 padrões de nome identificados com contagens · 3 itens incomuns sinalizados com caminho e motivo · ordem de leitura justificada por padrões/posição estrutural. Primeira passada — revisar ao ler arquivos individuais.
