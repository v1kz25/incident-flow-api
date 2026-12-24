CREATE TABLE incident_postmortems (
    id BIGSERIAL PRIMARY KEY,
    incident_id BIGINT NOT NULL,
    impact VARCHAR(4000) NOT NULL,
    cause VARCHAR(4000) NOT NULL,
    actions VARCHAR(4000) NOT NULL,
    author_id BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_incident_postmortems_incident UNIQUE (incident_id),
    CONSTRAINT fk_incident_postmortems_incident FOREIGN KEY (incident_id) REFERENCES incidents (id) ON DELETE CASCADE,
    CONSTRAINT fk_incident_postmortems_author FOREIGN KEY (author_id) REFERENCES users (id)
);

ALTER TABLE incident_events DROP CONSTRAINT ck_incident_events_type;
ALTER TABLE incident_events ADD CONSTRAINT ck_incident_events_type CHECK (event_type IN (
    'CREATED', 'CONTENT_UPDATED', 'STATUS_CHANGED', 'ASSIGNMENT_CHANGED', 'COMMENT_ADDED', 'POSTMORTEM_SAVED'
));
