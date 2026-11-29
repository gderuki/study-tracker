package lv.gderuki.studytracker.service;

import lombok.RequiredArgsConstructor;
import lv.gderuki.studytracker.dto.StudySessionStageResponseDto;
import lv.gderuki.studytracker.entity.SessionStatus;
import lv.gderuki.studytracker.entity.StudySession;
import lv.gderuki.studytracker.entity.StudySessionStage;
import lv.gderuki.studytracker.entity.StudySessionStageType;
import lv.gderuki.studytracker.entity.StudySessionStageStatus;
import lv.gderuki.studytracker.entity.StudyTopic;
import lv.gderuki.studytracker.exception.ActiveSessionAlreadyExistsException;
import lv.gderuki.studytracker.exception.InvalidSessionStateException;
import lv.gderuki.studytracker.exception.InvalidStageStateException;
import lv.gderuki.studytracker.exception.SessionNotFoundException;
import lv.gderuki.studytracker.exception.TopicNotFoundException;
import lv.gderuki.studytracker.repository.StudySessionRepository;
import lv.gderuki.studytracker.repository.StudySessionStageRepository;
import lv.gderuki.studytracker.repository.StudyTopicRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.List;

@RequiredArgsConstructor
@Service
public class StudySessionService {

    private final StudySessionRepository studySessionRepository;
    private final StudyTopicRepository studyTopicRepository;
    private final StudySessionStageRepository studySessionStageRepository;

    @Transactional
    public StudySession startSession(Long topicId) {
        var studyTopic = studyTopicRepository.findById(topicId).orElseThrow(() -> new TopicNotFoundException("Topic doesn't exist!"));

        if (studySessionRepository.existsByStatus(SessionStatus.STARTED)) {
            throw new ActiveSessionAlreadyExistsException("Session already exists!");
        }

        StudySession newStudySession;
        var startedAt = Instant.now();

        try {
            newStudySession = studySessionRepository.saveAndFlush(new StudySession(null, startedAt, null, studyTopic, SessionStatus.STARTED));
        } catch (DataIntegrityViolationException e) {
            if (e.getCause() instanceof ConstraintViolationException cause
                    && "ux_study_session_single_started".equals(cause.getConstraintName())) {
                throw new ActiveSessionAlreadyExistsException("An active session already exists!");
            }

            throw e;
        }

        studySessionStageRepository.save(
                new StudySessionStage(newStudySession, StudySessionStageType.THEORY,
                        stageDuration(studyTopic, StudySessionStageType.THEORY), startedAt));

        return newStudySession;
    }

    public Optional<StudySession> findActiveSession() {
        return studySessionRepository.findStudySessionByStatus(SessionStatus.STARTED);
    }

    @Transactional(readOnly = true)
    public Optional<StudySessionStageResponseDto> findCurrentStage(Long sessionId) {
        var session = studySessionRepository.findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException("Session not found!"));
        if (session.getStatus() != SessionStatus.STARTED) {
            return Optional.empty();
        }
        return findCurrentStageEntity(sessionId)
                .map(stage -> stageResponse(stage, Instant.now()));
    }

    @Transactional
    public StudySessionStageResponseDto pauseStage(Long sessionId, Long stageId) {
        var stage = findStageForUpdate(sessionId, stageId);
        var now = Instant.now();
        stage.pause(now);
        return stageResponse(stage, now);
    }

    @Transactional
    public StudySessionStageResponseDto resumeStage(Long sessionId, Long stageId) {
        var stage = findStageForUpdate(sessionId, stageId);
        var now = Instant.now();
        stage.resume(now);
        return stageResponse(stage, now);
    }

    @Transactional
    public StudySessionStageResponseDto startNextStage(Long sessionId, Long stageId) {
        var stage = findStageForUpdate(sessionId, stageId);
        var nextType = switch (stage.getType()) {
            case THEORY -> StudySessionStageType.PRACTICE;
            case PRACTICE -> StudySessionStageType.INTERVIEW;
            case INTERVIEW -> throw new InvalidStageStateException("Interview is the last stage");
        };
        var now = Instant.now();
        stage.complete(now);
        studySessionStageRepository.flush();
        var duration = stageDuration(stage.getOwnerSession().getTopic(), nextType);
        var nextStage = studySessionStageRepository.save(
                new StudySessionStage(stage.getOwnerSession(), nextType, duration, now));
        return stageResponse(nextStage, now);
    }

    private int stageDuration(StudyTopic topic, StudySessionStageType type) {
        if (topic.getStageDurationSeconds() != null) {
            return topic.getStageDurationSeconds();
        }
        return type == StudySessionStageType.PRACTICE ? 3600 : 1800;
    }

    private Optional<StudySessionStage> findCurrentStageEntity(Long sessionId) {
        return studySessionStageRepository.findByOwnerSessionIdAndStatusIn(sessionId,
                List.of(StudySessionStageStatus.ONGOING, StudySessionStageStatus.PAUSED));
    }

    private StudySessionStage findStageForUpdate(Long sessionId, Long stageId) {
        var session = studySessionRepository.findByIdForUpdate(sessionId)
                .orElseThrow(() -> new SessionNotFoundException("Session not found!"));
        if (session.getStatus() != SessionStatus.STARTED) {
            throw new InvalidSessionStateException("Only a started session can change its stage");
        }
        var stage = findCurrentStageEntity(sessionId)
                .orElseThrow(() -> new InvalidStageStateException("Session has no current stage"));
        if (!stage.getId().equals(stageId)) {
            throw new InvalidStageStateException("The current stage has changed");
        }
        return stage;
    }

    private StudySessionStageResponseDto stageResponse(StudySessionStage stage, Instant now) {
        return new StudySessionStageResponseDto(stage.getId(), stage.getType(), stage.getStatus(),
                stage.getDurationInSeconds(), stage.remainingTime(now).toMillis(), now);
    }

    @Transactional
    public StudySession completeSession(Long sessionId) {
        var session = studySessionRepository.findByIdForUpdate(sessionId)
                .orElseThrow(() -> new SessionNotFoundException("Session not found!"));

        var now = Instant.now();
        session.completeSession(now);
        findCurrentStageEntity(sessionId).ifPresent(stage -> stage.complete(now));

        return studySessionRepository.save(session);
    }

}
