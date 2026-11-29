package lv.gderuki.studytracker.service;

import lombok.RequiredArgsConstructor;
import lv.gderuki.studytracker.dto.StudySessionHistoryPageDto;
import lv.gderuki.studytracker.dto.StudySessionHistoryResponseDto;
import lv.gderuki.studytracker.dto.StudyStageHistoryResponseDto;
import lv.gderuki.studytracker.entity.SessionStatus;
import lv.gderuki.studytracker.entity.StudySessionStage;
import lv.gderuki.studytracker.repository.StudySessionRepository;
import lv.gderuki.studytracker.repository.StudySessionStageRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StudySessionHistoryService {

    private final StudySessionRepository studySessionRepository;
    private final StudySessionStageRepository studySessionStageRepository;

    @Transactional(readOnly = true)
    public StudySessionHistoryPageDto findHistory(int page) {
        var sessions = studySessionRepository.findByStatus(SessionStatus.COMPLETED,
                PageRequest.of(page, 20));
        if (sessions.isEmpty()) {
            return new StudySessionHistoryPageDto(List.of(), page, false);
        }
        var ids = sessions.stream().map(session -> session.getId()).toList();
        var stagesBySession = studySessionStageRepository.findByOwnerSessionIdIn(ids).stream()
                .collect(Collectors.groupingBy(stage -> stage.getOwnerSession().getId()));
        var content = sessions.stream().map(session -> {
            var stages = stagesBySession.getOrDefault(session.getId(), List.of()).stream()
                    .sorted(Comparator.comparing(StudySessionStage::getType))
                    .map(stage -> new StudyStageHistoryResponseDto(stage.getType(), stage.getDurationInSeconds(),
                            stage.activeTime().map(duration -> duration.toMillis()).orElse(null)))
                    .toList();
            Long activeMillis = stages.isEmpty() || stages.stream().anyMatch(stage -> stage.activeMillis() == null)
                    ? null : stages.stream().mapToLong(StudyStageHistoryResponseDto::activeMillis).sum();
            return new StudySessionHistoryResponseDto(session.getId(), session.getTopic().getId(),
                    session.getTopic().getTitle(), session.getStartTime(), session.getEndTime(), activeMillis, stages);
        }).toList();
        return new StudySessionHistoryPageDto(content, page, sessions.hasNext());
    }
}
