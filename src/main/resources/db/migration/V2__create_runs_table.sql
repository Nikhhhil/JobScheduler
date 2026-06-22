CREATE TABLE IF NOT EXISTS runs (
    id          BIGINT   NOT NULL AUTO_INCREMENT,
    job_id      BIGINT   NOT NULL,
    status      VARCHAR(20) NOT NULL,
    started_at  DATETIME,
    finished_at DATETIME,
    duration_ms BIGINT,
    error_msg   TEXT,
    PRIMARY KEY (id),
    CONSTRAINT fk_runs_job FOREIGN KEY (job_id) REFERENCES jobs(id) ON DELETE CASCADE
);
