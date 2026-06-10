# Quickstart — Validação da feature Payment Processing

**Feature**: 002-payment-processing · Guia de validação ponta a ponta (não é implementação).

> Detalhes de regra estão em [data-model.md](data-model.md) e [spec.md](spec.md). Contrato em [contracts/payment-api.yaml](contracts/payment-api.yaml).

## Pré-requisitos

- Java 21, Maven, Docker (PostgreSQL 16 via Testcontainers).
- Módulo `br.gov.sifap.payment` compilando; stub de `BeneficiaryQuery` disponível para os testes.
- Tabela `monetary_index` populada para as competências de teste (carga administrativa).

## Comandos

```bash
# Testes de equivalência (paridade com o legado) + unit
cd backend && ./mvnw -Dtest='br.gov.sifap.payment.**' test

# Subir a aplicação local (perfil dev)
docker compose up -d postgres
./mvnw spring-boot:run
```

## Cenários de validação (mapeados a FR / Success Criteria)

### 1. Cálculo do benefício (US1 · FR-001/002/003 · SC-002)

- Calcular para um beneficiário ativo com fatores conhecidos → bruto = produto dos 5 fatores × (1+reajuste), **truncado**.
- Valor 125,567 → resultado **125,56** (não 125,57).
- Beneficiário suspenso → rejeitado (não gera pagamento).

### 2. Descontos com teto e exceção judicial (US2 · FR-004/005/006 · SC-004)

- Bruto R$ 1000 + desconto não judicial R$ 400 → aplicado **R$ 300**.
- Bruto R$ 1000 + desconto judicial R$ 500 → aplicado **R$ 500**.
- Truncamento ocorrido → **1 evento de auditoria** registrado (verificar trilha).

### 3. Folha mensal unificada (US3 · FR-010/011/015 · SC-001/003/006)

- 10 ativos + 2 suspensos → **10 pagamentos** gerados.
- Comparar cálculo da folha com o avulso para o mesmo beneficiário/competência → **bruto e líquido idênticos** (SC-001).
- Rodar a folha 2× na mesma competência → **sem duplicatas** (SC-003).
- Disparar avulso durante a folha da mesma competência → **HTTP 409** (SC-006).

### 4. Correção retroativa IPCA (US4 · FR-012/013)

- Período com índice na `monetary_index` e diferença positiva → atualiza o pagamento.
- Registro já corrigido → ignorado.
- Competência **sem** índice → **HTTP 422** (falha explícita), nada é gravado.

## Critério de pronto desta feature

- [ ] Todos os testes de equivalência passam (SC-002).
- [ ] SC-001 a SC-006 verificados pelos cenários acima.
- [ ] Cada PR de implementação cita o REQ-ID/FR e o `source_legacy` no commit.
