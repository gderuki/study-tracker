package lv.gderuki.studytracker.repository;

import lv.gderuki.studytracker.entity.StudyTopic;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.List;

public interface StudyStatisticsRepository extends Repository<StudyTopic, Long> {

    @Query(value = """
            WITH stage_times AS (
                SELECT stage.id, stage.session_id, stage.type,
                       CASE WHEN stage.status = 'COMPLETED' AND stage.completed_at IS NOT NULL
                                 AND stage.completed_at >= stage.started_at
                                 AND EXTRACT(EPOCH FROM (stage.completed_at - stage.started_at)) * 1000 >= stage.accumulated_pause_millis
                            THEN LEAST(stage.duration_in_seconds::bigint * 1000,
                                       FLOOR(EXTRACT(EPOCH FROM (stage.completed_at - stage.started_at)) * 1000)::bigint
                                       - stage.accumulated_pause_millis)
                       END AS active_millis
                FROM study_session_stage stage
                JOIN study_session session ON session.id = stage.session_id
                WHERE session.status = 'COMPLETED'
            ), session_times AS (
                SELECT session.id, session.topic_id,
                       CASE WHEN COUNT(stage.id) > 0 AND COUNT(stage.id) = COUNT(stage.active_millis)
                            THEN SUM(stage.active_millis) END AS active_millis,
                       COALESCE(SUM(stage.active_millis) FILTER (WHERE stage.type = 'THEORY'), 0) AS theory_millis,
                       COALESCE(SUM(stage.active_millis) FILTER (WHERE stage.type = 'PRACTICE'), 0) AS practice_millis,
                       COALESCE(SUM(stage.active_millis) FILTER (WHERE stage.type = 'INTERVIEW'), 0) AS interview_millis
                FROM study_session session
                LEFT JOIN stage_times stage ON stage.session_id = session.id
                WHERE session.status = 'COMPLETED'
                GROUP BY session.id, session.topic_id
            )
            SELECT topic.id AS "topicId", topic.title AS "topicTitle", topic.is_test_topic AS "testTopic",
                   COUNT(session.id) AS "completedSessions",
                   COUNT(session.id) FILTER (WHERE session.active_millis IS NULL) AS "incompleteSessions",
                   COALESCE(SUM(session.active_millis), 0) AS "activeMillis",
                   COALESCE(SUM(session.theory_millis) FILTER (WHERE session.active_millis IS NOT NULL), 0) AS "theoryMillis",
                   COALESCE(SUM(session.practice_millis) FILTER (WHERE session.active_millis IS NOT NULL), 0) AS "practiceMillis",
                   COALESCE(SUM(session.interview_millis) FILTER (WHERE session.active_millis IS NOT NULL), 0) AS "interviewMillis"
            FROM study_topic topic
            LEFT JOIN session_times session ON session.topic_id = topic.id
            WHERE :includeTestTopics OR NOT topic.is_test_topic
            GROUP BY topic.id, topic.title, topic.is_test_topic
            ORDER BY "activeMillis" DESC, topic.title, topic.id
            """, nativeQuery = true)
    List<TopicStatisticsProjection> findTopicStatistics(boolean includeTestTopics);
}
