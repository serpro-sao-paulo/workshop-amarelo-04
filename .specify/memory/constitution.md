<!-- Sync Impact Report
  VERSION CHANGE: (template / no prior version) → 1.0.0
  BUMP RATIONALE: First ratification — all placeholders replaced; no prior version existed.
  MODIFIED PRINCIPLES: n/a (first edition)
  ADDED SECTIONS: Core Principles (I–V), Technology Stack, Quality Gates, Governance
  REMOVED SECTIONS: n/a
  TEMPLATES UPDATED:
    - .specify/templates/plan-template.md ✅ aligned (Constitution Check section validated)
    - .specify/templates/spec-template.md ✅ aligned (source_legacy requirement present)
    - .specify/templates/tasks-template.md ✅ aligned (TDD ordering respected)
    - .github/copilot-instructions.md ✅ source of truth used to derive all principles
  DEFERRED TODOs: none — all placeholders resolved.
-->

# SIFAP 2.0 Constitution

## Core Principles

### I. Spec-Driven Development with Legacy Traceability (NON-NEGOTIABLE)

Every feature MUST start from a confirmed requirement in `02-spec-moderna/SPECIFICATION.md`
or `specs/<NNN>-feature/spec.md`. Every requirement MUST carry a `source_legacy:` line pointing
to `01-arqueologia/legado-sifap/natural-programs/*.NSN`, `*.ddm`, or `[GREENFIELD] <justification>`.
The CI job `legacy-traceability` rejects PRs that omit `source_legacy`. No feature may begin
coding before the spec and plan artefacts exist under `specs/<NNN>-feature/`.

### II. Test-First Development (NON-NEGOTIABLE)

TDD MUST be applied to all business logic: equivalence tests against the legacy `.NSN` scenarios
are written first (red), approved by the team, and MUST fail before implementation begins.
The Red → Green → Refactor cycle is strictly enforced. Unit tests are mandatory for all domain
rules; integration tests (Testcontainers + PostgreSQL) are mandatory for persistence and
cross-context communication. No PR may merge without passing tests that cover the changed logic.

### III. Monetary Precision and Truncation

All monetary calculations MUST use `BigDecimal` with scale 2 and `RoundingMode.DOWN` (truncation,
not rounding). Using `double` or `float` for money is a hard rejection. This rule derives from
the legacy SIFAP behaviour (CALCBENF/CALCDSCT) confirmed in Estágio 1 and enforced in
`br.gov.sifap.payment.domain.Money`.

### IV. Modular Monolith Boundaries

The system is a single deployable Modular Monolith (`br.gov.sifap`). Each bounded context is
a package under that root. Only `api/` sub-packages and explicitly exported SPI interfaces are
public; `domain/`, `service/`, and `repository/` are internal. Cross-context communication MUST
go through defined SPI interfaces (synchronous reads) or domain events (`@TransactionalEventListener`,
ADR-003). Direct cross-context database access is forbidden. Boundaries are verified by
Spring Modulith and ArchUnit tests (T041).

### V. Security, Observability and OWASP Compliance

Sensitive data (CPF, benefit values) MUST be masked in all logs and API responses for
non-privileged profiles (REQ-SEC-001). SQL access MUST use JPA/JPQL only — no string
concatenation. CORS must be configured explicitly; no wildcard `*` in production.
Authentication MUST use OAuth2/JWT (Spring Security). Azure resources MUST use Managed Identity.
All security decisions MUST reference OWASP Top 10. Terraform secrets MUST use
`azurerm_key_vault_secret` — never in `locals` or `variables`.

## Technology Stack

- **Backend**: Java 21 + Spring Boot 3.3 + JPA/Hibernate + PostgreSQL 16
- **Frontend**: Next.js 15 (App Router) + TypeScript 5 strict + Tailwind CSS + shadcn/ui
- **Containers**: Docker + Docker Compose
- **IaC**: Terraform (Azure provider ~> 3.x) — one module per Azure service area
- **CI/CD**: GitHub Actions
- **Testing**: JUnit 5 + Testcontainers (backend); Vitest + Testing Library (frontend)
- **Approved AI tooling only**: GitHub Copilot (Ask + Plan + Agent). No alternative AI assistants.

## Quality Gates

- `source_legacy:` present on every requirement — enforced by CI `legacy-traceability`.
- `@Transactional` only on service layer — never on repositories or controllers.
- `@Valid` + Bean Validation on all controller inputs.
- `Optional` for nullable returns from public methods — never return `null`.
- OpenAPI/Swagger annotations on all REST endpoints.
- `terraform fmt` and `terraform validate` must pass before commit.
- Equivalence tests (against `.NSN` golden scenarios) must pass before merging any payment
  calculation change.
- All Azure resources tagged with `project`, `environment`, `owner`.

## Governance

This Constitution supersedes all informal practices. Amendments require:

1. A documented rationale (principle addition = MINOR bump; redefinition/removal = MAJOR bump;
   clarifications = PATCH bump).
2. Review by at least one peer before merging to `main`.
3. Propagation to dependent templates (plan-template, spec-template, tasks-template) in the
   same PR.

All PRs and code reviews MUST verify compliance with this Constitution. Complexity beyond the
Modular Monolith pattern (e.g., extracting a microservice) MUST be justified in an ADR.
Use `.github/copilot-instructions.md` as the runtime guidance file for Copilot agents.

**Version**: 1.0.0 | **Ratified**: 2026-06-10 | **Last Amended**: 2026-06-10
