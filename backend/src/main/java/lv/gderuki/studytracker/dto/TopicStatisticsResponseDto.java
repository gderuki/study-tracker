package lv.gderuki.studytracker.dto;

public record TopicStatisticsResponseDto(
        Long topicId,
        String topicTitle,
        boolean testTopic,
        long completedSessions,
        long incompleteSessions,
        long activeMillis,
        long theoryMillis,
        long practiceMillis,
        long interviewMillis
) {
}
