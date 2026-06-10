<!-- markdownlint-disable MD013 MD025 MD026 MD028 MD029 MD034 MD040 MD051 MD060 -->

# ADR-003: Registro de auditoria via domain event (escrita transversal)

**Data**: 2026-06-10
**Status**: Aceita
**Decisores**: @architect + equipe (Estágio 2)

## Contexto

A auditoria do SIFAP é **transversal**: no legado, o subprograma `LOGAUDIT` é chamado por praticamente todos os programas, e os batches gravam diretamente no DDM `AUDITORIA` (ex.: `BATCHCON` em [BATCHCON.NSN#L249](../../01-arqueologia/legado-sifap/natural-programs/BATCHCON.NSN#L249)). O registro é **imutável** com retenção legal de 10 anos (IN-TCU 63/2010 — ver [AUDITORIA.ddm](../../01-arqueologia/legado-sifap/adabas-ddms/AUDITORIA.ddm)).

No mapa de bounded contexts, Auditoria foi aceita como **contexto próprio** dono do DDM `AUDITORIA`, mas com alto acoplamento de _entrada_ ([bounded-contexts.md](bounded-contexts.md), H4). Precisamos decidir **como** os demais contextos (Beneficiário, Pagamento, Conciliação) registram eventos sem violar a fronteira de propriedade do dado.

Além disso, MYS-015 mostrou que `RELAUDIT` **esconde exclusões** (`EX`) da exibição ([RELAUDIT.NSN#L101](../../01-arqueologia/legado-sifap/natural-programs/RELAUDIT.NSN#L101)) — a spec moderna **não** deve herdar esse filtro.

## Opções Consideradas

### Opção 1: Cada contexto escreve direto na tabela `audit_event`

- **Descrição**: todos os módulos têm acesso de escrita à tabela de auditoria (como o legado faz com o DDM).
- **Vantagens**: simples; menos indireção.
- **Desvantagens**:
  - Viola a propriedade de dados do contexto de Auditoria — qualquer módulo pode gravar formato inconsistente.
  - Regras de imutabilidade/retenção espalhadas; difícil garantir append-only.
- **Risco**: trilha inconsistente; um bug em qualquer módulo corrompe a auditoria.
- **Esforço**: lower (inicial), higher (manutenção).

### Opção 2: Chamada de interface síncrona (`AuditService.record(...)`)

- **Descrição**: contexto de Auditoria expõe `recordAuditEvent(event)`; os demais o chamam in-process.
- **Vantagens**:
  - Mantém a propriedade do dado e centraliza as regras de imutabilidade no dono.
  - Simples de testar; chamada in-process (Modular Monolith).
- **Desvantagens**:
  - Acoplamento temporal: se a auditoria falhar, a operação de negócio pode falhar junto.
- **Risco**: indisponibilidade da auditoria bloqueia operações (mitigável com transação local).
- **Esforço**: same.

### Opção 3: Domain event (`AuditEventRecorded`) consumido pelo contexto de Auditoria (RECOMENDADA)

- **Descrição**: cada contexto **publica** um domain event in-process; o contexto de Auditoria **assina** e persiste no `audit_event`. Publicação dentro da mesma transação do agregado (outbox/transactional events do Spring).
- **Vantagens**:
  - Desacopla os produtores do detalhe de persistência da auditoria.
  - Centraliza imutabilidade/retenção e exibição completa (sem filtro de `EX`) no dono.
  - Encaixa no acoplamento real (escrita transversal, leitura isolada).
- **Desvantagens**:
  - Mais infraestrutura (publisher/listener, garantia transacional).
- **Risco**: evento perdido se publicado fora da transação (contingência: usar eventos transacionais/outbox).
- **Esforço**: higher (setup), same (uso).

## Decisão

**Adotamos a Opção 3 (domain event `AuditEventRecorded`).** Os contextos de Beneficiário, Pagamento e Conciliação publicam o evento dentro da transação do agregado; o contexto de Auditoria assina e persiste em `audit_event` (append-only). A consulta da trilha (`queryAuditTrail`) **exibe todas as ações, incluindo `EX`** — corrigindo MYS-015.

## Justificativa

A auditoria é escrita por todos e lida por um só — exatamente o formato de um produtor/consumidor por evento. O domain event preserva a propriedade do dado (só o dono persiste e aplica imutabilidade/retenção), evita que cada módulo conheça o schema da auditoria e centraliza a correção do filtro de exclusões. A chamada síncrona (Opção 2) acoplaria a disponibilidade da auditoria às operações de negócio; a escrita direta (Opção 1) destruiria a fronteira. O custo extra de infraestrutura é aceitável num Modular Monolith com eventos in-process transacionais.

## Consequências

### Positivas

- Trilha consistente e imutável, com regras de retenção num único lugar.
- Exibição completa (inclui exclusões) — conformidade IN-TCU 63/2010.
- Produtores desacoplados do schema de auditoria.

### Negativas

- Infraestrutura de eventos transacionais a montar (mitigação: usar `@TransactionalEventListener`/outbox do Spring).
- Depuração distribuída entre publisher e listener (mitigação: correlação por `ID-CORRELACAO`, já existente no DDM).

### Riscos

- Evento publicado fora da transação se perde (contingência: outbox + teste de integração garantindo atomicidade evento+agregado).

## Requisitos Relacionados

- Contexto: Auditoria & Conformidade ([bounded-contexts.md](bounded-contexts.md), H4).
- Regras: RAUD-1..2; LOGAUDIT (transversal).
- Mistério: **MYS-015** (resolvido — exibição não herda o filtro de `EX`).
- Mapeamento: campos MU antes/depois → `JSONB` (ver [ADR-001](adr-001-mapeamento-adabas-jpa.md)).
