ALTER TABLE study_topic
    ADD COLUMN is_test_topic BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE study_topic
SET is_test_topic = TRUE
WHERE title = 'Проверка таймера'
  AND category = 'Testing'
  AND stage_duration_seconds = 3;
