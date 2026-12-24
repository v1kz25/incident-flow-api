CREATE TABLE incident_comments (
    id BIGSERIAL PRIMARY KEY,
    incident_id BIGINT NOT NULL,
    author_id BIGINT NOT NULL,
    body VARCHAR(4000) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_incident_comments_incident FOREIGN KEY (incident_id) REFERENCES incidents (id) ON DELETE CASCADE,
    CONSTRAINT fk_incident_comments_author FOREIGN KEY (author_id) REFERENCES users (id)
);

CREATE TABLE incident_events (
    id BIGSERIAL PRIMARY KEY,
    incident_id BIGINT NOT NULL,
    actor_id BIGINT NOT NULL,
    event_type VARCHAR(40) NOT NULL,
    summary VARCHAR(500) NOT NULL,
    comment_id BIGINT,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_incident_events_incident FOREIGN KEY (incident_id) REFERENCES incidents (id) ON DELETE CASCADE,
    CONSTRAINT fk_incident_events_actor FOREIGN KEY (actor_id) REFERENCES users (id),
    CONSTRAINT fk_incident_events_comment FOREIGN KEY (comment_id) REFERENCES incident_comments (id) ON DELETE SET NULL,
    CONSTRAINT ck_incident_events_type CHECK (event_type IN (
        'CREATED', 'CONTENT_UPDATED', 'STATUS_CHANGED', 'ASSIGNMENT_CHANGED', 'COMMENT_ADDED'
    ))
);

CREATE INDEX idx_incident_comments_incident_id ON incident_comments (incident_id, created_at, id);
CREATE INDEX idx_incident_events_incident_id ON incident_events (incident_id, created_at, id);
