package lv.gderuki.studytracker.dto;

import java.time.Instant;
import java.util.List;

public record StudySessionHistoryResponseDto(
        Long id,
        Long topicId,
        String topicTitle,
        Instant startTime,
        Instant endTime,
        Long activeMillis,
        List<StudyStageHistoryResponseDto> stages
) {
}
