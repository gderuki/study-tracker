package lv.gderuki.studytracker.entity;

import lv.gderuki.studytracker.exception.InvalidStageStateException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class StudySessionStageTest {

    private static final Instant START = Instant.parse("2026-11-25T10:00:00Z");

    @Test
    void shouldAccumulateTwoPauses() {
        var stage = newStage();
        stage.pause(START.plusSeconds(600));
        assertEquals(StudySessionStageStatus.PAUSED, stage.getStatus());
        assertEquals(START.plusSeconds(600), stage.getPausedAt());
        stage.resume(START.plusSeconds(1500));
        stage.pause(START.plusSeconds(1800));
        stage.resume(START.plusSeconds(2400));

        assertEquals(Duration.ofMinutes(25), stage.getAccumulatedPause());
        assertEquals(START, stage.getStartedAt());
        assertNull(stage.getPausedAt());
        assertEquals(StudySessionStageStatus.ONGOING, stage.getStatus());
    }

    @Test
    void shouldRejectRepeatedPauseWithoutChangingState() {
        var stage = newStage();
        var pausedAt = START.plusSeconds(600);
        stage.pause(pausedAt);
        assertThrows(InvalidStageStateException.class, () -> stage.pause(pausedAt.plusSeconds(60)));
        assertPaused(stage, pausedAt);
    }

    @Test
    void shouldRejectResumeWhileOngoing() {
        var stage = newStage();
        assertThrows(InvalidStageStateException.class, () -> stage.resume(START));
        assertOngoing(stage);
    }

    @Test
    void shouldRejectInvalidPauseTimeWithoutChangingState() {
        var stage = newStage();
        assertThrows(IllegalArgumentException.class, () -> stage.pause(null));
        assertOngoing(stage);
        assertThrows(IllegalArgumentException.class, () -> stage.pause(START.minusNanos(1)));
        assertOngoing(stage);
    }

    @Test
    void shouldRejectInvalidResumeTimeWithoutChangingState() {
        var stage = newStage();
        var pausedAt = START.plusSeconds(600);
        stage.pause(pausedAt);
        assertThrows(IllegalArgumentException.class, () -> stage.resume(null));
        assertPaused(stage, pausedAt);
        assertThrows(IllegalArgumentException.class, () -> stage.resume(pausedAt.minusNanos(1)));
        assertPaused(stage, pausedAt);
    }

    @Test
    void shouldAllowZeroLengthPause() {
        var stage = newStage();
        stage.pause(START);
        stage.resume(START);
        assertOngoing(stage);
    }

    @Test
    void shouldRejectNullStartTime() {
        assertThrows(IllegalArgumentException.class, () -> new StudySessionStage(session(), StudySessionStageType.THEORY, 30, null));
    }

    @Test
    void shouldCreateOngoingStageWithRequiredFields() {
        var session = session();
        var stage = new StudySessionStage(session, StudySessionStageType.THEORY, 30, START);
        assertSame(session, stage.getOwnerSession());
        assertEquals(StudySessionStageType.THEORY, stage.getType());
        assertEquals(30, stage.getDurationInMinutes());
        assertOngoing(stage);
    }

    @Test
    void shouldRejectMissingSessionOrType() {
        assertThrows(IllegalArgumentException.class,
                () -> new StudySessionStage(null, StudySessionStageType.THEORY, 30, START));
        assertThrows(IllegalArgumentException.class,
                () -> new StudySessionStage(session(), null, 30, START));
    }

    @Test
    void shouldRejectNonPositiveDuration() {
        assertThrows(IllegalArgumentException.class,
                () -> new StudySessionStage(session(), StudySessionStageType.THEORY, 0, START));
        assertThrows(IllegalArgumentException.class,
                () -> new StudySessionStage(session(), StudySessionStageType.THEORY, -1, START));
    }

    private StudySessionStage newStage() {
        return new StudySessionStage(session(), StudySessionStageType.THEORY, 30, START);
    }

    private StudySession session() {
        var topic = new StudyTopic(null, "Testing", "Java", "Stage tests", false);
        return new StudySession(null, START, null, topic, SessionStatus.STARTED);
    }

    private void assertPaused(StudySessionStage stage, Instant pausedAt) {
        assertEquals(StudySessionStageStatus.PAUSED, stage.getStatus());
        assertEquals(pausedAt, stage.getPausedAt());
        assertEquals(Duration.ZERO, stage.getAccumulatedPause());
        assertEquals(START, stage.getStartedAt());
    }

    private void assertOngoing(StudySessionStage stage) {
        assertEquals(StudySessionStageStatus.ONGOING, stage.getStatus());
        assertNull(stage.getPausedAt());
        assertEquals(Duration.ZERO, stage.getAccumulatedPause());
        assertEquals(START, stage.getStartedAt());
    }
}
