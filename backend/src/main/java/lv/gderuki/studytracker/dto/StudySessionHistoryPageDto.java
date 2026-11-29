package lv.gderuki.studytracker.dto;

import java.util.List;

public record StudySessionHistoryPageDto(
        List<StudySessionHistoryResponseDto> content,
        int page,
        boolean hasNext
) {
}
