ALTER TABLE study_session_stage
    RENAME COLUMN duration_in_minutes TO duration_in_seconds;

UPDATE study_session_stage
SET duration_in_seconds = duration_in_seconds * 60;

ALTER TABLE study_topic
    ADD COLUMN stage_duration_seconds INTEGER,
    ADD CONSTRAINT ck_study_topic_positive_stage_duration CHECK (stage_duration_seconds > 0);

INSERT INTO study_topic (title, category, description, is_nice_to_have, stage_duration_seconds)
VALUES ('Проверка таймера', 'Testing',
        'Теория, практика и интервью по 3 секунды. Переход к следующему этапу — по кнопке. Для проверки таймера и звука.',
        TRUE, 3);
