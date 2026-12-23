CREATE TABLE teams (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    CONSTRAINT uk_teams_name UNIQUE (name)
);

ALTER TABLE users
    ADD COLUMN team_id BIGINT,
    ADD CONSTRAINT fk_users_team FOREIGN KEY (team_id) REFERENCES teams (id);

ALTER TABLE incidents
    ADD COLUMN assignee_id BIGINT,
    ADD COLUMN team_id BIGINT,
    ADD CONSTRAINT fk_incidents_assignee FOREIGN KEY (assignee_id) REFERENCES users (id),
    ADD CONSTRAINT fk_incidents_team FOREIGN KEY (team_id) REFERENCES teams (id);

CREATE INDEX idx_users_team_id ON users (team_id);
CREATE INDEX idx_incidents_assignee_id ON incidents (assignee_id);
CREATE INDEX idx_incidents_team_id ON incidents (team_id);
