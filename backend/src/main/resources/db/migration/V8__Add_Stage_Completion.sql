ALTER TABLE study_session_stage
    ADD COLUMN completed_at TIMESTAMP(6) WITH TIME ZONE;

CREATE UNIQUE INDEX ux_study_session_stage_type
    ON study_session_stage (session_id, type);

CREATE UNIQUE INDEX ux_study_session_stage_current
    ON study_session_stage (session_id)
    WHERE status IN ('ONGOING', 'PAUSED');
