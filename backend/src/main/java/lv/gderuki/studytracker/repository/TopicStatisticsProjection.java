package lv.gderuki.studytracker.repository;

public interface TopicStatisticsProjection {
    Long getTopicId();
    String getTopicTitle();
    boolean getTestTopic();
    long getCompletedSessions();
    long getIncompleteSessions();
    long getActiveMillis();
    long getTheoryMillis();
    long getPracticeMillis();
    long getInterviewMillis();
}
