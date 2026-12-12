CREATE TABLE job_profiles (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    title       VARCHAR(120)  NOT NULL,
    description VARCHAR(1000) NULL,
    min_cgpa    DECIMAL(4,2)  NOT NULL,
    created_at  DATETIME(6)   NOT NULL,
    updated_at  DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_job_profiles_title (title)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE job_profile_required_skills (
    job_profile_id BIGINT      NOT NULL,
    skill          VARCHAR(80) NOT NULL,
    PRIMARY KEY (job_profile_id, skill),
    CONSTRAINT fk_required_skills_job FOREIGN KEY (job_profile_id)
        REFERENCES job_profiles (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE job_profile_preferred_skills (
    job_profile_id BIGINT      NOT NULL,
    skill          VARCHAR(80) NOT NULL,
    PRIMARY KEY (job_profile_id, skill),
    CONSTRAINT fk_preferred_skills_job FOREIGN KEY (job_profile_id)
        REFERENCES job_profiles (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE screenings (
    id                       BIGINT       NOT NULL AUTO_INCREMENT,
    job_profile_id           BIGINT       NOT NULL,
    source                   VARCHAR(20)  NOT NULL,
    candidate_name           VARCHAR(150) NOT NULL,
    email                    VARCHAR(160) NULL,
    phone                    VARCHAR(40)  NULL,
    file_name                VARCHAR(255) NULL,
    detected_language        VARCHAR(12)  NULL,
    translated               BOOLEAN      NOT NULL DEFAULT FALSE,
    cgpa                     DECIMAL(4,2) NULL,
    skill_score              INT          NOT NULL,
    overall_score            INT          NOT NULL,
    status                   VARCHAR(20)  NOT NULL,
    extracted_skills         TEXT         NULL,
    matched_required_skills  TEXT         NULL,
    missing_required_skills  TEXT         NULL,
    matched_preferred_skills TEXT         NULL,
    reasons                  TEXT         NULL,
    warnings                 TEXT         NULL,
    resume_text              LONGTEXT     NULL,
    created_at               DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    KEY idx_screenings_job (job_profile_id),
    KEY idx_screenings_status (status),
    KEY idx_screenings_created (created_at),
    CONSTRAINT fk_screenings_job FOREIGN KEY (job_profile_id)
        REFERENCES job_profiles (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
