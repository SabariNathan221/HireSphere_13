-- Reproduces the rule from the original Colab notebook: CGPA >= 8.0, no skill requirements.
INSERT INTO job_profiles (title, description, min_cgpa, created_at, updated_at)
VALUES ('General screening (CGPA only)',
        'Default profile that reproduces the original project rule: shortlist candidates with CGPA of 8.0 or higher. Edit or add profiles with required skills.',
        8.00, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6));
