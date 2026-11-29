package lv.gderuki.studytracker.dto;

import lv.gderuki.studytracker.entity.StudySessionStageType;

public record StudyStageHistoryResponseDto(
        StudySessionStageType type,
        int durationInSeconds,
        Long activeMillis
) {
}
