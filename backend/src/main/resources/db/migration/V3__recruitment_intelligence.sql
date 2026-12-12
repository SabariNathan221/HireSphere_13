-- Additive only: no existing column or row is removed.
ALTER TABLE job_profiles
    MODIFY description TEXT NULL,
    ADD COLUMN details_json TEXT NULL,
    ADD COLUMN is_open BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE screenings
    ADD COLUMN profile_json      LONGTEXT     NULL,
    ADD COLUMN evaluation_json   LONGTEXT     NULL,
    ADD COLUMN eligibility       VARCHAR(20)  NULL,
    ADD COLUMN decision          VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    ADD COLUMN decision_reason   VARCHAR(500) NULL,
    ADD COLUMN experience_months INT          NULL,
    ADD KEY idx_screenings_decision (decision),
    ADD KEY idx_screenings_job_score (job_profile_id, overall_score);

CREATE TABLE users (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    username      VARCHAR(80)  NOT NULL,
    full_name     VARCHAR(120) NOT NULL,
    password_hash VARCHAR(200) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    created_at    DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE user_sessions (
    token_hash VARCHAR(64) NOT NULL,
    user_id    BIGINT      NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    PRIMARY KEY (token_hash),
    CONSTRAINT fk_sessions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE candidate_events (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    screening_id BIGINT        NOT NULL,
    type         VARCHAR(20)   NOT NULL,
    author       VARCHAR(80)   NOT NULL,
    from_value   VARCHAR(20)   NULL,
    to_value     VARCHAR(20)   NULL,
    note         VARCHAR(2000) NULL,
    created_at   DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    KEY idx_events_screening (screening_id, created_at),
    CONSTRAINT fk_events_screening FOREIGN KEY (screening_id) REFERENCES screenings (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
