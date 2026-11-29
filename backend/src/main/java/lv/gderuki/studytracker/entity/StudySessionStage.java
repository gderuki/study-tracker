package lv.gderuki.studytracker.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lv.gderuki.studytracker.converter.DurationMillisConverter;
import lv.gderuki.studytracker.exception.InvalidStageStateException;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Entity
@Table(name = "study_session_stage")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StudySessionStage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StudySessionStageType type;
    @Column(nullable = false)
    private int durationInSeconds;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private StudySession ownerSession;
    @Column(nullable = false)
    private Instant startedAt;
    private Instant pausedAt;
    private Instant completedAt;
    @Convert(converter = DurationMillisConverter.class)
    @Column(name = "accumulated_pause_millis", nullable = false)
    private Duration accumulatedPause = Duration.ZERO;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StudySessionStageStatus status = StudySessionStageStatus.ONGOING;


    public StudySessionStage(
            StudySession ownerSession,
            StudySessionStageType type,
            int durationInSeconds,
            Instant startedAt
    ) {
        if (ownerSession == null || type == null) {
            throw new IllegalArgumentException("Session and stage type must not be null");
        }
        if (durationInSeconds <= 0) {
            throw new IllegalArgumentException("Stage duration must be positive");
        }
        if (startedAt == null) {
            throw new IllegalArgumentException("Start time must not be null");
        }
        this.startedAt = startedAt;
        this.durationInSeconds = durationInSeconds;
        this.type = type;
        this.ownerSession = ownerSession;
    }

    public void pause(Instant now) {
        if (this.status != StudySessionStageStatus.ONGOING) {
            throw new InvalidStageStateException("Only an ongoing stage can be paused");
        }

        if (now == null || now.isBefore(startedAt)) {
            throw new IllegalArgumentException("Pause time must not be null or before start time");
        }

        if (remainingTime(now).isZero()) {
            throw new InvalidStageStateException("An expired stage cannot be paused");
        }

        this.pausedAt = now;
        this.status = StudySessionStageStatus.PAUSED;
    }

    public void resume(Instant now) {
        if (this.status != StudySessionStageStatus.PAUSED) {
            throw new InvalidStageStateException("Only a paused stage can be resumed");
        }

        if (now == null || now.isBefore(pausedAt)) {
            throw new IllegalArgumentException("Resume time must not be null or before pause time");
        }

        var currentPause = Duration.between(pausedAt, now);
        this.accumulatedPause = accumulatedPause.plus(currentPause);
        this.status = StudySessionStageStatus.ONGOING;
        this.pausedAt = null;
    }

    public void complete(Instant now) {
        if (status != StudySessionStageStatus.ONGOING && status != StudySessionStageStatus.PAUSED) {
            throw new InvalidStageStateException("Only an ongoing or paused stage can be completed");
        }
        if (now == null || now.isBefore(startedAt) || pausedAt != null && now.isBefore(pausedAt)) {
            throw new IllegalArgumentException("Completion time must not be null or before stage time");
        }
        if (status == StudySessionStageStatus.PAUSED) {
            accumulatedPause = accumulatedPause.plus(Duration.between(pausedAt, now));
        }
        pausedAt = null;
        completedAt = now;
        status = StudySessionStageStatus.COMPLETED;
    }

    public Optional<Duration> activeTime() {
        if (status != StudySessionStageStatus.COMPLETED || completedAt == null) {
            return Optional.empty();
        }
        var elapsed = Duration.between(startedAt, completedAt).minus(accumulatedPause);
        if (elapsed.isNegative()) {
            return Optional.empty();
        }
        var duration = Duration.ofSeconds(durationInSeconds);
        return Optional.of(elapsed.compareTo(duration) > 0 ? duration : elapsed);
    }

    public Duration remainingTime(Instant now) {
        if (now == null || now.isBefore(startedAt)) {
            throw new IllegalArgumentException(
                    "Calculation time must not be null or before start time");
        }

        var calculatedAt = switch (status) {
            case ONGOING -> now;
            case PAUSED -> pausedAt;
            case COMPLETED -> completedAt;
            default -> throw new InvalidStageStateException("Stage has not started");
        };
        var studyTime = Duration.between(startedAt, calculatedAt).minus(accumulatedPause);
        var remaining = Duration.ofSeconds(durationInSeconds).minus(studyTime);

        return remaining.isNegative() ? Duration.ZERO : remaining;
    }
}
