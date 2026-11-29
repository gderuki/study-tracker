package lv.gderuki.studytracker.dto;

import lv.gderuki.studytracker.entity.StudySessionStageStatus;
import lv.gderuki.studytracker.entity.StudySessionStageType;

import java.time.Instant;

public record StudySessionStageResponseDto(
        Long id,
        StudySessionStageType type,
        StudySessionStageStatus status,
        int durationInMinutes,
        long remainingMillis,
        Instant calculatedAt
) {
}
