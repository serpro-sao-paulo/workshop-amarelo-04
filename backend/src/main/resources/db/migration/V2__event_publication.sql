-- Flyway migration V2: Spring Modulith event publication table
-- Required by spring-modulith-starter-jpa for transactional domain event tracking.
-- source: Spring Modulith reference documentation (standard schema)
-- ADR-003: Audit via domain event (@TransactionalEventListener)

CREATE TABLE event_publication (
    id               UUID        NOT NULL PRIMARY KEY,
    listener_id      TEXT        NOT NULL,
    event_type       TEXT        NOT NULL,
    serialized_event TEXT        NOT NULL,
    publication_date TIMESTAMPTZ NOT NULL,
    completion_date  TIMESTAMPTZ
);

CREATE INDEX idx_event_publication_completion
    ON event_publication (completion_date);
