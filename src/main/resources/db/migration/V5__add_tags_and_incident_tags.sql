CREATE TABLE tags (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(40) NOT NULL,
    CONSTRAINT uk_tags_name UNIQUE (name)
);

CREATE TABLE incident_tags (
    incident_id BIGINT NOT NULL,
    tag_id BIGINT NOT NULL,
    PRIMARY KEY (incident_id, tag_id),
    CONSTRAINT fk_incident_tags_incident FOREIGN KEY (incident_id) REFERENCES incidents (id) ON DELETE CASCADE,
    CONSTRAINT fk_incident_tags_tag FOREIGN KEY (tag_id) REFERENCES tags (id) ON DELETE CASCADE
);

CREATE INDEX idx_incident_tags_tag_id ON incident_tags (tag_id);
CREATE INDEX idx_incidents_severity ON incidents (severity);
CREATE INDEX idx_incidents_created_at_id ON incidents (created_at DESC, id DESC);
