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
    void shouldAllowPauseJustBeforeDeadline() {
        var stage = newStage();
        var pausedAt = START.plusSeconds(1800).minusNanos(1);

        stage.pause(pausedAt);

        assertPaused(stage, pausedAt);
        assertEquals(Duration.ofNanos(1), stage.remainingTime(pausedAt));
    }

    @Test
    void shouldRejectPauseAtAndAfterDeadlineWithoutChangingState() {
        var stage = newStage();

        assertThrows(InvalidStageStateException.class, () -> stage.pause(START.plusSeconds(1800)));
        assertOngoing(stage);
        assertThrows(InvalidStageStateException.class, () -> stage.pause(START.plusSeconds(7200)));
        assertOngoing(stage);
    }

    @Test
    void shouldAccountForAccumulatedPauseWhenCheckingDeadline() {
        var stage = newStage();
        stage.pause(START.plusSeconds(600));
        stage.resume(START.plusSeconds(1500));
        var deadline = START.plusSeconds(2700);

        assertThrows(InvalidStageStateException.class, () -> stage.pause(deadline));
        assertThrows(InvalidStageStateException.class, () -> stage.pause(deadline.plusSeconds(1)));
        assertEquals(StudySessionStageStatus.ONGOING, stage.getStatus());
        assertNull(stage.getPausedAt());
        assertEquals(Duration.ofMinutes(15), stage.getAccumulatedPause());
        assertEquals(START, stage.getStartedAt());

        stage.pause(deadline.minusNanos(1));

        assertEquals(StudySessionStageStatus.PAUSED, stage.getStatus());
        assertEquals(deadline.minusNanos(1), stage.getPausedAt());
        assertEquals(Duration.ofMinutes(15), stage.getAccumulatedPause());
        assertEquals(Duration.ofNanos(1), stage.remainingTime(deadline));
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
        assertThrows(IllegalArgumentException.class, () -> new StudySessionStage(session(), StudySessionStageType.THEORY, 1800, null));
    }

    @Test
    void shouldCreateOngoingStageWithRequiredFields() {
        var session = session();
        var stage = new StudySessionStage(session, StudySessionStageType.THEORY, 1800, START);
        assertSame(session, stage.getOwnerSession());
        assertEquals(StudySessionStageType.THEORY, stage.getType());
        assertEquals(1800, stage.getDurationInSeconds());
        assertOngoing(stage);
    }

    @Test
    void shouldRejectMissingSessionOrType() {
        assertThrows(IllegalArgumentException.class,
                () -> new StudySessionStage(null, StudySessionStageType.THEORY, 1800, START));
        assertThrows(IllegalArgumentException.class,
                () -> new StudySessionStage(session(), null, 1800, START));
    }

    @Test
    void shouldRejectNonPositiveDuration() {
        assertThrows(IllegalArgumentException.class,
                () -> new StudySessionStage(session(), StudySessionStageType.THEORY, 0, START));
        assertThrows(IllegalArgumentException.class,
                () -> new StudySessionStage(session(), StudySessionStageType.THEORY, -1, START));
    }

    private StudySessionStage newStage() {
        return new StudySessionStage(session(), StudySessionStageType.THEORY, 1800, START);
    }

    @Test
    void shouldCalculateRemainingTimeWithoutPauses() {
        var stage = newStage();
        assertEquals(Duration.ofMinutes(30), stage.remainingTime(START));
        assertEquals(Duration.ofMinutes(20), stage.remainingTime(START.plusSeconds(600)));
        assertOngoing(stage);
    }

    @Test
    void shouldFreezeRemainingTimeWhilePaused() {
        var stage = newStage();
        var pausedAt = START.plusSeconds(600);
        stage.pause(pausedAt);
        assertEquals(Duration.ofMinutes(20), stage.remainingTime(pausedAt));
        assertEquals(Duration.ofMinutes(20), stage.remainingTime(START.plusSeconds(7200)));
        assertPaused(stage, pausedAt);
    }

    @Test
    void shouldCalculateRemainingTimeAfterMultiplePauses() {
        var stage = newStage();
        stage.pause(START.plusSeconds(600));
        stage.resume(START.plusSeconds(1500));
        stage.pause(START.plusSeconds(1800));
        stage.resume(START.plusSeconds(2400));

        assertEquals(Duration.ofMinutes(15), stage.remainingTime(START.plusSeconds(2400)));
        assertEquals(Duration.ofMinutes(10), stage.remainingTime(START.plusSeconds(2700)));
        stage.pause(START.plusSeconds(2700));
        assertEquals(Duration.ofMinutes(10), stage.remainingTime(START.plusSeconds(7200)));
        assertEquals(Duration.ofMinutes(25), stage.getAccumulatedPause());
    }

    @Test
    void shouldReturnZeroAtAndAfterDeadline() {
        var stage = newStage();
        assertEquals(Duration.ofNanos(1), stage.remainingTime(START.plusSeconds(1800).minusNanos(1)));
        assertEquals(Duration.ZERO, stage.remainingTime(START.plusSeconds(1800)));
        assertEquals(Duration.ZERO, stage.remainingTime(START.plusSeconds(7200)));
        assertOngoing(stage);
    }

    @Test
    void shouldRejectInvalidCalculationTimeWithoutChangingState() {
        var stage = newStage();
        assertThrows(IllegalArgumentException.class, () -> stage.remainingTime(null));
        assertThrows(IllegalArgumentException.class, () -> stage.remainingTime(START.minusNanos(1)));
        assertOngoing(stage);
    }

    @Test
    void shouldCompleteStageAndFreezeRemainingTime() {
        var stage = newStage();
        var completedAt = START.plusSeconds(600);

        stage.complete(completedAt);

        assertEquals(StudySessionStageStatus.COMPLETED, stage.getStatus());
        assertEquals(completedAt, stage.getCompletedAt());
        assertEquals(Duration.ofMinutes(10), stage.activeTime().orElseThrow());
        assertNull(stage.getPausedAt());
        assertEquals(Duration.ofMinutes(20), stage.remainingTime(START.plusSeconds(7200)));
        assertThrows(InvalidStageStateException.class, () -> stage.complete(START.plusSeconds(1200)));
        assertThrows(InvalidStageStateException.class, () -> stage.pause(completedAt));
        assertThrows(InvalidStageStateException.class, () -> stage.resume(completedAt));
        assertEquals(completedAt, stage.getCompletedAt());
    }

    @Test
    void shouldExpireTenSecondStageWithoutCompletingIt() {
        var stage = new StudySessionStage(session(), StudySessionStageType.THEORY, 10, START);

        assertEquals(Duration.ofSeconds(10), stage.remainingTime(START));
        assertEquals(Duration.ofSeconds(1), stage.remainingTime(START.plusSeconds(9)));
        assertEquals(Duration.ZERO, stage.remainingTime(START.plusSeconds(10)));
        assertEquals(StudySessionStageStatus.ONGOING, stage.getStatus());
        assertNull(stage.getCompletedAt());
    }

    @Test
    void shouldCompletePausedStageWithoutCountingPauseAsStudyTime() {
        var stage = newStage();
        stage.pause(START.plusSeconds(600));
        stage.resume(START.plusSeconds(900));
        stage.pause(START.plusSeconds(1200));

        stage.complete(START.plusSeconds(1800));

        assertEquals(StudySessionStageStatus.COMPLETED, stage.getStatus());
        assertNull(stage.getPausedAt());
        assertEquals(Duration.ofMinutes(15), stage.getAccumulatedPause());
        assertEquals(Duration.ofMinutes(15), stage.remainingTime(START.plusSeconds(7200)));
        assertEquals(Duration.ofMinutes(15), stage.activeTime().orElseThrow());
    }

    @Test
    void shouldCompleteExpiredStageWithZeroRemainingTime() {
        var stage = newStage();

        stage.complete(START.plusSeconds(7200));

        assertEquals(StudySessionStageStatus.COMPLETED, stage.getStatus());
        assertEquals(Duration.ZERO, stage.remainingTime(START.plusSeconds(10800)));
        assertEquals(Duration.ofMinutes(30), stage.activeTime().orElseThrow());
    }

    @Test
    void shouldNotReportActiveTimeForUnfinishedStage() {
        var stage = newStage();
        assertTrue(stage.activeTime().isEmpty());
        stage.pause(START.plusSeconds(60));
        assertTrue(stage.activeTime().isEmpty());
    }

    @Test
    void shouldRejectInvalidCompletionTimeWithoutChangingState() {
        var stage = newStage();
        assertThrows(IllegalArgumentException.class, () -> stage.complete(null));
        assertThrows(IllegalArgumentException.class, () -> stage.complete(START.minusNanos(1)));
        assertOngoing(stage);
        assertNull(stage.getCompletedAt());
        var pausedAt = START.plusSeconds(600);
        stage.pause(pausedAt);
        assertThrows(IllegalArgumentException.class, () -> stage.complete(pausedAt.minusNanos(1)));
        assertPaused(stage, pausedAt);
        assertNull(stage.getCompletedAt());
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
