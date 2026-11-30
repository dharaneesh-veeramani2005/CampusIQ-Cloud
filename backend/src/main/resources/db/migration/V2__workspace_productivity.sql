-- Additive migration; V1 and existing academic data are preserved.
CREATE TABLE personal_tasks (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL,
    owner_id BIGINT NOT NULL,
    title VARCHAR(160) NOT NULL,
    due_date DATE NOT NULL,
    priority VARCHAR(12) NOT NULL CHECK (priority IN ('LOW','MEDIUM','HIGH')),
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (owner_id) REFERENCES users(id)
);
CREATE INDEX idx_tasks_owner_due ON personal_tasks(owner_id,completed,due_date);
CREATE TABLE announcements (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL,
    author_id BIGINT NOT NULL,
    offering_id BIGINT,
    title VARCHAR(160) NOT NULL,
    body VARCHAR(4000) NOT NULL,
    archived BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (author_id) REFERENCES users(id),
    FOREIGN KEY (offering_id) REFERENCES offerings(id)
);
CREATE INDEX idx_announcements_scope ON announcements(archived,offering_id,created_at);
CREATE TABLE announcement_reads (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL,
    announcement_id BIGINT NOT NULL,
    reader_id BIGINT NOT NULL,
    UNIQUE (announcement_id,reader_id),
    FOREIGN KEY (announcement_id) REFERENCES announcements(id),
    FOREIGN KEY (reader_id) REFERENCES users(id)
);
