<!-- markdownlint-disable MD013 MD025 MD026 MD028 MD029 MD034 MD040 MD051 MD060 -->

# SPECIFICATION — SIFAP 2.0

![ESTÁGIO 02 Spec Moderna](https://img.shields.io/badge/ESTÁGIO-02%20Spec%20Moderna-F25022?style=for-the-badge) ![NOTAÇÃO EARS](https://img.shields.io/badge/NOTAÇÃO-EARS-1A1A1A?style=for-the-badge) ![AGENTE @architect](https://img.shields.io/badge/AGENTE-@architect-737373?style=for-the-badge)

> Produzido por `/write-ears-spec`. Fonte: [business-rules-catalog.md](../01-arqueologia/business-rules-catalog.md) (52 regras), [bounded-contexts.md](bounded-contexts.md) (4 contextos), ADRs 001–003 e [mysteries-found.md](../01-arqueologia/mysteries-found.md) (mistérios resolvidos).
>
> **Regra de ouro:** todo REQ tem `source_legacy:` apontando para `.NSN`/`.ddm` ou `[GREENFIELD] + justificativa`. Mistérios não viram REQ — viram Open Questions (todos já resolvidos, ver §final).

**Versão:** 1.0 · **Data:** 2026-06-10 · **Status:** Para revisão

## Convenções

- Padrões EARS: Ubiquitous · Event-driven · State-driven · Optional · Unwanted · Complex.
- IDs: `REQ-<CTX>-NNN` onde CTX ∈ {BEN (Beneficiário), PAY (Pagamento), REC (Conciliação), AUD (Auditoria), SEC (Segurança/transversal)}.
- Valores monetários: `BigDecimal`, escala 2, **truncamento** (não arredondamento) — paridade com o legado (MYS-001/BENF-11).

---

## Bounded Context: Gestão de Beneficiário

### REQ-BEN-001 · Validação de CPF na admissão

- **EARS Pattern:** Unwanted
- **Texto:** Se o CPF informado for inválido pelo dígito verificador (módulo 11), então o SIFAP não deve permitir a inclusão ou alteração do beneficiário.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/CADBENEF.NSN#L112`, `01-arqueologia/legado-sifap/natural-programs/VALBENEF.NSN#L115`
- **Source Rule:** CADB-1, VALB-1 (Confirmada — RN-001)
- **Critérios de Aceite:**
  - [ ] Dado CPF com DV incorreto, quando incluir beneficiário, então retorna erro de validação e não persiste.
  - [ ] Dado CPF com todos os dígitos iguais (ex.: 11111111111), quando validar, então é rejeitado.
  - [ ] Dado CPF válido, quando incluir, então persiste com sucesso.

### REQ-BEN-002 · Unicidade de CPF ativo

- **EARS Pattern:** Unwanted
- **Texto:** Se já existir beneficiário com o mesmo CPF na operação de inclusão, então o SIFAP não deve permitir um segundo cadastro.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/CADBENEF.NSN#L150`
- **Source Rule:** CADB-2 (Confirmada — RN-002)
- **Critérios de Aceite:**
  - [ ] Dado CPF já cadastrado, quando incluir, então retorna conflito (HTTP 409).
  - [ ] Dado CPF inexistente em operação de alteração, então retorna não encontrado (HTTP 404).

### REQ-BEN-003 · Limite de dependentes

- **EARS Pattern:** Unwanted
- **Texto:** Se o beneficiário já possuir 5 dependentes ativos, então o SIFAP não deve permitir a inclusão de um sexto dependente.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/CADDEPEND.NSN#L62`, `01-arqueologia/legado-sifap/adabas-ddms/BENEFICIARIO.ddm`
- **Source Rule:** CADD-1 (Confirmada por sign-off do gestor — MYS-006: limite = 5)
- **Critérios de Aceite:**
  - [ ] Dado beneficiário com 5 dependentes, quando incluir o 6º, então rejeita.
  - [ ] Dado beneficiário com 4 dependentes, quando incluir o 5º, então aceita.
  - [ ] A tabela `dependent` tem constraint que impede mais de 5 por beneficiário.

### REQ-BEN-004 · Parentesco válido do dependente

- **EARS Pattern:** Unwanted
- **Texto:** Se o parentesco do dependente não for um dos valores válidos (FI, CO, IR, OU), então o SIFAP não deve permitir a inclusão.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/CADDEPEND.NSN#L84`
- **Source Rule:** CADD-2 (Inferida — promovida: decisão da equipe, valida domínio de parentesco)
- **Critérios de Aceite:**
  - [ ] Dado parentesco "XX", quando incluir dependente, então rejeita.
  - [ ] Dado parentesco "FI", quando incluir, então aceita.

### REQ-BEN-005 · Elegibilidade por status, idade e renda

- **EARS Pattern:** State-driven
- **Texto:** Enquanto o beneficiário não estiver com status ativo ('A'), o SIFAP deve considerá-lo inelegível.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/VALELEG.NSN#L155`
- **Source Rule:** VELE-2 (Confirmada — doc §4.2)
- **Critérios de Aceite:**
  - [ ] Dado beneficiário suspenso ('S'), quando validar elegibilidade, então inelegível com motivo "suspenso".
  - [ ] Dado beneficiário cancelado ('C') ou desligado ('D'), então inelegível.
  - [ ] Dado beneficiário ativo ('A'), então esta verificação de status passa.

### REQ-BEN-005b · Elegibilidade por faixa de renda do programa

- **EARS Pattern:** State-driven
- **Texto:** Enquanto a renda familiar do beneficiário exceder a renda máxima do programa, o SIFAP deve considerá-lo inelegível.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/VALELEG.NSN#L202`
- **Source Rule:** VELE-4 (Confirmada — doc §4.2)
- **Critérios de Aceite:**
  - [ ] Dada renda acima do teto do programa, então inelegível com motivo de renda.
  - [ ] Dada renda dentro do teto, então esta verificação passa.

### REQ-BEN-005c · Elegibilidade por faixa etária do programa

- **EARS Pattern:** State-driven
- **Texto:** Enquanto a idade do beneficiário estiver fora do intervalo [IDADE-MIN, IDADE-MAX] do programa, o SIFAP deve considerá-lo inelegível.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/VALELEG.NSN#L183`
- **Source Rule:** VELE-3 (Inferida — promovida: decisão da equipe)
- **Critérios de Aceite:**
  - [ ] Dada idade abaixo do mínimo do programa, então inelegível.
  - [ ] Dada idade acima do máximo do programa, então inelegível.

### REQ-BEN-006a · Elegibilidade de programa assistencial ('A')

- **EARS Pattern:** Complex
- **Texto:** Enquanto o programa for do tipo assistencial ('A'), quando a renda exceder R$ 600 sem dependentes ou a documentação estiver incompleta, o SIFAP deve marcar o beneficiário como inelegível.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/VALELEG.NSN#L214`
- **Source Rule:** VELE-5 (Inferida — promovida: decisão da equipe)
- **Critérios de Aceite:**
  - [ ] Dado programa 'A', renda R$ 700, 0 dependentes, então inelegível.
  - [ ] Dado programa 'A' com documentação incompleta, então inelegível.

### REQ-BEN-006b · Elegibilidade de programa previdenciário ('P')

- **EARS Pattern:** State-driven
- **Texto:** Enquanto o programa for do tipo previdenciário ('P') e a idade do beneficiário for inferior a 60 anos, o SIFAP deve considerá-lo inelegível.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/VALELEG.NSN#L214`
- **Source Rule:** VELE-5 (Inferida — promovida)
- **Critérios de Aceite:**
  - [ ] Dado programa 'P', idade 58, então inelegível.
  - [ ] Dado programa 'P', idade 62, então esta verificação passa.

### REQ-BEN-006c · Elegibilidade de programa de trabalho ('T')

- **EARS Pattern:** State-driven
- **Texto:** Enquanto o programa for do tipo trabalho ('T') e a idade do beneficiário estiver fora do intervalo de 16 a 65 anos, o SIFAP deve considerá-lo inelegível.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/VALELEG.NSN#L214`
- **Source Rule:** VELE-5 (Inferida — promovida)
- **Critérios de Aceite:**
  - [ ] Dado programa 'T', idade 70, então inelegível.
  - [ ] Dado programa 'T', idade 30, então esta verificação passa.

### REQ-BEN-007 · Sem bypass de elegibilidade por região

- **EARS Pattern:** Ubiquitous
- **Texto:** O SIFAP deve aplicar todas as verificações de elegibilidade a todos os beneficiários, sem exceção por código de região.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/VALELEG.NSN#L143` (comportamento legado **removido** por decisão — MYS-005)
- **Source Rule:** VELE-1 (Mistério resolvido — gestor confirmou remoção do bypass região 99)
- **Critérios de Aceite:**
  - [ ] Dado beneficiário com região 99, quando validar elegibilidade, então as verificações normais são aplicadas (sem atalho).
  - [ ] Nenhum caminho de código permite pular a validação por valor de região.

### REQ-BEN-008 · Idade avançada não suspende benefício

- **EARS Pattern:** Unwanted
- **Texto:** Se um beneficiário tiver mais de 75 anos, então o SIFAP não deve alterar automaticamente seu status para suspenso.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/CADBENEF.NSN#L182` (comportamento legado **corrigido** — MYS-016)
- **Source Rule:** CADB-4 (Mistério resolvido — gestor confirmou: bug, não preservar)
- **Critérios de Aceite:**
  - [ ] Dado beneficiário de 80 anos, quando incluir/alterar, então status permanece 'A' (ativo).
  - [ ] Não há regra que derive status a partir da idade.

---

## Bounded Context: Processamento de Pagamento

### REQ-PAY-001 · Cálculo do valor do benefício (fórmula canônica)

- **EARS Pattern:** Event-driven
- **Texto:** Quando o cálculo de um benefício é solicitado, o SIFAP deve computar o valor bruto como `VLR-BASE × FATOR-REG × FATOR-FAM × FATOR-RND × FATOR-IDADE × (1 + FATOR-REAJUSTE)`, truncado a 2 casas decimais.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/CALCBENF.NSN#L225`
- **Source Rule:** BENF-1 (Mistério resolvido — MYS-001: fórmula multiplicativa é canônica)
- **Critérios de Aceite:**
  - [ ] Dados fatores conhecidos, quando calcular, então o bruto é o produto dos 5 fatores × (1+reajuste), truncado.
  - [ ] Resultado 125,567 é truncado para 125,56 (não arredondado).

### REQ-PAY-002 · Fator de renda por faixa

- **EARS Pattern:** State-driven
- **Texto:** Enquanto a renda familiar estiver dentro de uma faixa, o SIFAP deve aplicar o fator correspondente (≤300=1,0; ≤600=0,85; ≤1000=0,70; ≤1500=0,55; acima=0,40), usando a primeira faixa cujo teto seja ≥ renda.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/CALCBENF.NSN#L120`
- **Source Rule:** BENF-5 (Confirmada — RN-018)
- **Critérios de Aceite:**
  - [ ] Dada renda R$ 500, então fator = 0,85.
  - [ ] Dada renda R$ 5000, então fator = 0,40.

### REQ-PAY-003 · Cálculo do benefício só para beneficiário ativo

- **EARS Pattern:** Unwanted
- **Texto:** Se o beneficiário não estiver com status ativo ('A'), então o SIFAP não deve gerar pagamento para ele.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/CALCBENF.NSN#L160`, `01-arqueologia/legado-sifap/natural-programs/BATCHPGT.NSN#L189`
- **Source Rule:** BENF-2, BPGT-1 (Confirmada — doc §5.1)
- **Critérios de Aceite:**
  - [ ] Dado 10 ativos + 2 suspensos, quando rodar a folha, então 10 pagamentos são gerados.
  - [ ] Dado beneficiário suspenso, quando calcular avulso, então rejeita.

### REQ-PAY-004 · Teto de descontos não judiciais

- **EARS Pattern:** Unwanted
- **Texto:** Se o total de descontos não judiciais exceder 30% do valor bruto, então o SIFAP deve truncar o total ao teto de 30%; descontos judiciais (tipo 'J') não têm teto.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/CALCDSCT.NSN#L165`, `#L123`
- **Source Rule:** DSCT-1 (Confirmada — RN-021; comportamento "truncar" confirmado em MYS-002)
- **Critérios de Aceite:**
  - [ ] Dado bruto R$ 1000 e desconto 'I' R$ 400, então desconto aplicado = R$ 300.
  - [ ] Dado bruto R$ 1000 e desconto 'J' R$ 500, então desconto aplicado = R$ 500.
  - [ ] Dado mix 'I' R$ 250 + 'J' R$ 400, então total = R$ 650.

### REQ-PAY-005 · Auditoria de truncamento de desconto

- **EARS Pattern:** Event-driven
- **Texto:** Quando o total de descontos é truncado ao teto de 30%, o SIFAP deve registrar um evento de auditoria com o valor solicitado e o valor aplicado.
- **source_legacy:** `[GREENFIELD]` — correção de conformidade (o legado trunca silenciosamente; ver MYS-002 e ADR-003)
- **Source Rule:** MYS-002 (correção de conformidade)
- **Critérios de Aceite:**
  - [ ] Dado truncamento aplicado, então existe 1 evento de auditoria com valores antes/depois.
  - [ ] Dado nenhum truncamento, então nenhum evento de truncamento é gerado.

### REQ-PAY-006 · Contribuição social progressiva

- **EARS Pattern:** Ubiquitous
- **Texto:** O SIFAP deve aplicar a contribuição social obrigatória por faixa de valor bruto: ≤500=3%, ≤1000=5%, ≤2000=7%, acima=9%.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/CALCDSCT.NSN#L58`, `#L99`
- **Source Rule:** DSCT-2 (Confirmada por sign-off — MYS-004: alíquotas 3/5/7/9% vigentes)
- **Critérios de Aceite:**
  - [ ] Dado bruto R$ 800, então contribuição = 5%.
  - [ ] Dado bruto R$ 2500, então contribuição = 9%.

### REQ-PAY-007 · 13º benefício em dezembro

- **EARS Pattern:** Event-driven
- **Texto:** Quando a competência for de dezembro (mês = 12), o SIFAP deve incluir uma parcela de 13º no pagamento, identificada pelo tipo 'D'.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/CALCBENF.NSN#L242`
- **Source Rule:** BENF-8 (Inferida — promovida: decisão da equipe, regra sazonal de alto valor)
- **Critérios de Aceite:**
  - [ ] Dada competência 202612, então o pagamento tem tipo = 'D' e inclui a parcela de 13º.
  - [ ] A parcela de 13º é calculada como `VLR-BASE × FATOR-REG × FATOR-IDADE` e somada ao bruto.
  - [ ] Dada competência 202606, então não há 13º.

### REQ-PAY-008 · Abono natalino para programa assistencial

- **EARS Pattern:** Optional
- **Texto:** Onde o programa for do tipo assistencial ('A') e a competência for dezembro, o SIFAP deve adicionar abono natalino de 15% do valor do benefício.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/CALCBENF.NSN#L250`
- **Source Rule:** BENF-9 (Inferida — promovida: decisão da equipe)
- **Critérios de Aceite:**
  - [ ] Dado programa 'A' em dezembro, então abono = 15% do benefício.
  - [ ] Dado programa 'P' em dezembro, então abono = 0.

### REQ-PAY-009 · Valor líquido não negativo

- **EARS Pattern:** Unwanted
- **Texto:** Se o valor líquido (bruto − descontos) for negativo, então o SIFAP deve registrar o líquido como zero.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/CALCBENF.NSN#L266`
- **Source Rule:** BENF-10 (Inferida — promovida: decisão da equipe, piso de proteção)
- **Critérios de Aceite:**
  - [ ] Dado descontos > bruto, então líquido = 0.
  - [ ] Dado descontos < bruto, então líquido = bruto − descontos.

### REQ-PAY-010 · Cálculo unificado na folha mensal

- **EARS Pattern:** Ubiquitous
- **Texto:** O SIFAP deve produzir, na folha mensal, o mesmo valor de benefício e de descontos que o cálculo avulso produziria para o mesmo beneficiário e competência, aplicando os descontos completos (teto 30%, judicial, contribuição).
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/BATCHPGT.NSN#L240`, `#L307` (duplicação legada **eliminada** — ADR-002, MYS-013/014)
- **Source Rule:** BPGT-3, BPGT-4 (Mistério resolvido — cálculo unificado)
- **Critérios de Aceite:**
  - [ ] Dado o mesmo beneficiário e competência, o cálculo avulso e o da folha produzem o mesmo bruto e líquido.
  - [ ] A folha mensal aplica os descontos completos do REQ-PAY-004/006 (não o 3% simplificado).

### REQ-PAY-011 · Idempotência da folha mensal

- **EARS Pattern:** Unwanted
- **Texto:** Se já existir pagamento para o beneficiário na competência processada, então o SIFAP não deve gerar um pagamento duplicado.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/BATCHPGT.NSN#L197`
- **Source Rule:** BPGT-1 (Confirmada — doc §5.1)
- **Critérios de Aceite:**
  - [ ] Dado a folha rodada duas vezes na mesma competência, então cada beneficiário tem no máximo 1 pagamento.

### REQ-PAY-012 · Correção retroativa por IPCA externalizado

- **EARS Pattern:** Event-driven
- **Texto:** Quando uma correção retroativa é solicitada para um período, o SIFAP deve recalcular o valor pelo índice IPCA acumulado obtido de fonte de dados configurável, corrigindo apenas registros ainda não corrigidos e somente quando a diferença for positiva.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/CALCCORR.NSN#L128` (tabela hardcoded **externalizada** — MYS-003)
- **Source Rule:** CORR-1, CORR-2 (Inferida — promovida; correção de MYS-003)
- **Critérios de Aceite:**
  - [ ] Dado registro já corrigido, quando corrigir, então é ignorado.
  - [ ] Dada diferença ≤ 0, então não atualiza.

### REQ-PAY-013 · Competência sem índice falha explicitamente

- **EARS Pattern:** Unwanted
- **Texto:** Se não houver índice IPCA disponível para a competência solicitada, então o SIFAP deve falhar explicitamente com erro, nunca aplicar correção zero silenciosa.
- **source_legacy:** `[GREENFIELD]` — correção de bug (MYS-003: legado retornava acumulado 1,0 sem erro)
- **Source Rule:** MYS-003 (correção de bug)
- **Critérios de Aceite:**
  - [ ] Dada competência sem índice, quando corrigir, então retorna erro e não grava.

### REQ-PAY-014 · Estados explícitos do pagamento

- **EARS Pattern:** Ubiquitous
- **Texto:** O SIFAP deve representar o ciclo de vida do pagamento por uma máquina de estados explícita, com estado inicial "gerado" na criação.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/BATCHPGT.NSN#L330` (MYS-018: status 'G' canônico)
- **Source Rule:** BPGT-2 (Mistério resolvido)
- **Critérios de Aceite:**
  - [ ] Dado um pagamento recém-gerado, então seu estado é "gerado".
  - [ ] Transições inválidas de estado são rejeitadas.

---

## Bounded Context: Conciliação Bancária

### REQ-REC-001 · Conciliação com retorno CNAB

- **EARS Pattern:** Event-driven
- **Texto:** Quando um arquivo de retorno CNAB é importado, o SIFAP deve conciliar cada item com o pagamento correspondente e atualizar seu status (confirmado/rejeitado).
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/BATCHCON.NSN#L106`, `#L178`
- **Source Rule:** BCON-1 (Inferida — promovida: decisão da equipe, integração externa)
- **Critérios de Aceite:**
  - [ ] Dado retorno com confirmação, quando conciliar, então o pagamento fica confirmado.
  - [ ] Dado retorno com rejeição, então o pagamento fica rejeitado.

### REQ-REC-002 · Registro de divergências

- **EARS Pattern:** Unwanted
- **Texto:** Se um item do retorno não corresponder a nenhum pagamento ou divergir em valor, então o SIFAP deve registrar uma ocorrência de auditoria de divergência.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/BATCHCON.NSN#L167`, `#L249`
- **Source Rule:** BCON-1 (Inferida — promovida)
- **Critérios de Aceite:**
  - [ ] Dado item sem pagamento correspondente, então gera evento de auditoria de divergência.

---

## Bounded Context: Auditoria & Conformidade

### REQ-AUD-001 · Trilha de auditoria imutável

- **EARS Pattern:** Ubiquitous
- **Texto:** O SIFAP deve registrar de forma imutável (append-only) toda ação relevante (inclusão, alteração, exclusão, batch, divergência) com quem, quando, ação e entidade afetada.
- **source_legacy:** `01-arqueologia/legado-sifap/adabas-ddms/AUDITORIA.ddm`, `01-arqueologia/legado-sifap/natural-programs/RELAUDIT.NSN`
- **Source Rule:** RAUD-1, LOGAUDIT (Confirmada — IN-TCU 63/2010; ADR-003)
- **Critérios de Aceite:**
  - [ ] Dado qualquer evento de negócio, então existe 1 registro de auditoria correspondente.
  - [ ] Tentativa de UPDATE/DELETE em `audit_event` é rejeitada.

### REQ-AUD-002 · Exibição completa da trilha (inclui exclusões)

- **EARS Pattern:** Ubiquitous
- **Texto:** O SIFAP deve exibir todas as ações na consulta da trilha de auditoria, incluindo exclusões ('EX'), sem filtros ocultos.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/RELAUDIT.NSN#L101` (filtro de 'EX' **removido** — MYS-015, ADR-003)
- **Source Rule:** RAUD-1 (Mistério resolvido)
- **Critérios de Aceite:**
  - [ ] Dada uma exclusão registrada, quando consultar a trilha, então a exclusão aparece.
  - [ ] Nenhum tipo de ação é omitido da exibição por padrão.

### REQ-AUD-003 · Auditoria via domain event

- **EARS Pattern:** Event-driven
- **Texto:** Quando um contexto de negócio realiza uma ação auditável, o SIFAP deve publicar um domain event que o contexto de Auditoria persiste, dentro da transação do agregado.
- **source_legacy:** `[GREENFIELD]` — decisão arquitetural (ADR-003) que moderniza o `LOGAUDIT` transversal
- **Source Rule:** ADR-003
- **Critérios de Aceite:**
  - [ ] Dado um evento de negócio que falha na transação, então nenhum evento de auditoria é persistido (atomicidade).
  - [ ] Dado um evento bem-sucedido, então o evento de auditoria é persistido.

---

## Bounded Context: Segurança / Transversal

### REQ-SEC-001 · Mascaramento de CPF na exibição

- **EARS Pattern:** Ubiquitous
- **Texto:** O SIFAP deve mascarar o CPF nas telas de consulta e em logs, expondo dados sensíveis apenas a perfis autorizados.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/CONSBENF.NSN#L107`
- **Source Rule:** CONS-1 (Confirmada — boa prática de privacidade observada no legado)
- **Critérios de Aceite:**
  - [ ] Dada consulta por perfil comum, então o CPF é exibido mascarado.
  - [ ] CPF nunca aparece em texto plano nos logs.

### REQ-SEC-002 · Sem bypass de validação de documentos

- **EARS Pattern:** Unwanted
- **Texto:** Se um documento tiver um prefixo "especial" (ex.: 000, 999), então o SIFAP não deve pular a validação — todos os documentos passam pela mesma validação.
- **source_legacy:** `01-arqueologia/legado-sifap/natural-programs/VALDOCS.NSN#L48` (backdoor **removido** — MYS-017)
- **Source Rule:** VALD-2 (Mistério resolvido — segurança)
- **Critérios de Aceite:**
  - [ ] Dado documento com prefixo 999, quando validar, então segue a validação normal.

### REQ-SEC-003 · Autenticação OAuth2/JWT

- **EARS Pattern:** Ubiquitous
- **Texto:** O SIFAP deve autenticar usuários via OAuth2 com tokens JWT e autorizar operações por perfil (ADM/OPR/CON/AUD/SUP).
- **source_legacy:** `[GREENFIELD]` — o legado usa autenticação de terminal 3270; sistema moderno exige auth web segura (perfis observados no `AUDITORIA.ddm`)
- **Source Rule:** [GREENFIELD]
- **Critérios de Aceite:**
  - [ ] Dada requisição sem token válido, então retorna 401.
  - [ ] Dado perfil sem permissão, então retorna 403.

---

## Open Questions (Not Requirements Yet)

> Todos os mistérios `blocks-stage-2` foram **resolvidos** antes desta spec (ver [mysteries-found.md](../01-arqueologia/mysteries-found.md) §"Decisões de Resolução"). Mantidos aqui para rastreabilidade da decisão.

| Mistério    | Resolução aplicada na spec           | REQ relacionado          |
| ----------- | ------------------------------------ | ------------------------ |
| MYS-001     | Fórmula multiplicativa canônica      | REQ-PAY-001              |
| MYS-002     | Trunca + audita truncamento          | REQ-PAY-004, REQ-PAY-005 |
| MYS-003     | IPCA externalizado + falha explícita | REQ-PAY-012, REQ-PAY-013 |
| MYS-004     | Alíquotas 3/5/7/9% confirmadas       | REQ-PAY-006              |
| MYS-005     | Bypass região 99 removido            | REQ-BEN-007              |
| MYS-006     | Limite de dependentes = 5            | REQ-BEN-003              |
| MYS-013/014 | Cálculo unificado na folha           | REQ-PAY-010              |
| MYS-015     | Auditoria mostra exclusões           | REQ-AUD-002              |
| MYS-016     | Idade não suspende benefício         | REQ-BEN-008              |
| MYS-017     | Sem bypass de documento              | REQ-SEC-002              |
| MYS-018     | Estados explícitos de pagamento      | REQ-PAY-014              |

> Nenhuma pergunta aberta bloqueante remanescente. Itens fora de escopo desta passada (não bloqueiam): pro rata (MYS-008), integração CadÚnico, fator idade <18 (MYS-010, baixo impacto).

---

## Matriz de Rastreabilidade

| REQ-ID       | EARS         | source_legacy                        | Regra-fonte    | Contexto     |
| ------------ | ------------ | ------------------------------------ | -------------- | ------------ |
| REQ-BEN-001  | Unwanted     | CADBENEF.NSN#L112, VALBENEF.NSN#L115 | CADB-1, VALB-1 | Beneficiário |
| REQ-BEN-002  | Unwanted     | CADBENEF.NSN#L150                    | CADB-2         | Beneficiário |
| REQ-BEN-003  | Unwanted     | CADDEPEND.NSN#L62, BENEFICIARIO.ddm  | CADD-1         | Beneficiário |
| REQ-BEN-004  | Unwanted     | CADDEPEND.NSN#L84                    | CADD-2         | Beneficiário |
| REQ-BEN-005  | State-driven | VALELEG.NSN#L155                     | VELE-2         | Beneficiário |
| REQ-BEN-005b | State-driven | VALELEG.NSN#L202                     | VELE-4         | Beneficiário |
| REQ-BEN-005c | State-driven | VALELEG.NSN#L183                     | VELE-3         | Beneficiário |
| REQ-BEN-006a | Complex      | VALELEG.NSN#L214                     | VELE-5         | Beneficiário |
| REQ-BEN-006b | State-driven | VALELEG.NSN#L214                     | VELE-5         | Beneficiário |
| REQ-BEN-006c | State-driven | VALELEG.NSN#L214                     | VELE-5         | Beneficiário |
| REQ-BEN-007  | Ubiquitous   | VALELEG.NSN#L143 (removido)          | VELE-1         | Beneficiário |
| REQ-BEN-008  | Unwanted     | CADBENEF.NSN#L182 (corrigido)        | CADB-4         | Beneficiário |
| REQ-PAY-001  | Event-driven | CALCBENF.NSN#L225                    | BENF-1         | Pagamento    |
| REQ-PAY-002  | State-driven | CALCBENF.NSN#L120                    | BENF-5         | Pagamento    |
| REQ-PAY-003  | Unwanted     | CALCBENF.NSN#L160, BATCHPGT.NSN#L189 | BENF-2, BPGT-1 | Pagamento    |
| REQ-PAY-004  | Unwanted     | CALCDSCT.NSN#L165/L123               | DSCT-1         | Pagamento    |
| REQ-PAY-005  | Event-driven | [GREENFIELD]                         | MYS-002        | Pagamento    |
| REQ-PAY-006  | Ubiquitous   | CALCDSCT.NSN#L58/L99                 | DSCT-2         | Pagamento    |
| REQ-PAY-007  | Event-driven | CALCBENF.NSN#L242                    | BENF-8         | Pagamento    |
| REQ-PAY-008  | Optional     | CALCBENF.NSN#L250                    | BENF-9         | Pagamento    |
| REQ-PAY-009  | Unwanted     | CALCBENF.NSN#L266                    | BENF-10        | Pagamento    |
| REQ-PAY-010  | Ubiquitous   | BATCHPGT.NSN#L240/L307               | BPGT-3/4       | Pagamento    |
| REQ-PAY-011  | Unwanted     | BATCHPGT.NSN#L197                    | BPGT-1         | Pagamento    |
| REQ-PAY-012  | Event-driven | CALCCORR.NSN#L128                    | CORR-1/2       | Pagamento    |
| REQ-PAY-013  | Unwanted     | [GREENFIELD]                         | MYS-003        | Pagamento    |
| REQ-PAY-014  | Ubiquitous   | BATCHPGT.NSN#L330                    | BPGT-2         | Pagamento    |
| REQ-REC-001  | Event-driven | BATCHCON.NSN#L106/L178               | BCON-1         | Conciliação  |
| REQ-REC-002  | Unwanted     | BATCHCON.NSN#L167/L249               | BCON-1         | Conciliação  |
| REQ-AUD-001  | Ubiquitous   | AUDITORIA.ddm, RELAUDIT.NSN          | RAUD-1         | Auditoria    |
| REQ-AUD-002  | Ubiquitous   | RELAUDIT.NSN#L101 (removido)         | RAUD-1         | Auditoria    |
| REQ-AUD-003  | Event-driven | [GREENFIELD]                         | ADR-003        | Auditoria    |
| REQ-SEC-001  | Ubiquitous   | CONSBENF.NSN#L107                    | CONS-1         | Segurança    |
| REQ-SEC-002  | Unwanted     | VALDOCS.NSN#L48 (removido)           | VALD-2         | Segurança    |
| REQ-SEC-003  | Ubiquitous   | [GREENFIELD]                         | —              | Segurança    |

**Totais:** 34 REQs · 4 GREENFIELD (justificados) · 30 rastreados a `.NSN`/`.ddm` · 6 padrões EARS usados.

> Validado com a skill `ears-validate` em 10/06/2026: defeitos corrigidos — REQ-BEN-005 desmembrado em 005/005b/005c (condições compostas), REQ-BEN-006 em 006a/006b/006c (regras por tipo), REQ-PAY-007 reescrito para resposta única, REQ-PAY-010 reescrito para comportamento (sem detalhe de implementação). 100% conforme o checklist EARS.

---

## Próximos passos

1. `/design-modular-monolith` — C4 L1–L2, modelo de dados (tabelas dos 4 contextos) e esqueleto OpenAPI dos endpoints `/api/v1/...`.
2. Passagem H2 → Estágio 3 (`@builder`): cada REQ vira teste de equivalência + implementação Java, com `source_legacy` no commit.
3. Validação EARS com a skill `ears-validate` antes do sign-off.
