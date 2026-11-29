package lv.gderuki.studytracker;

import com.jayway.jsonpath.JsonPath;
import lv.gderuki.studytracker.entity.SessionStatus;
import lv.gderuki.studytracker.entity.StudySession;
import lv.gderuki.studytracker.entity.StudySessionStage;
import lv.gderuki.studytracker.entity.StudySessionStageStatus;
import lv.gderuki.studytracker.entity.StudySessionStageType;
import lv.gderuki.studytracker.repository.StudySessionRepository;
import lv.gderuki.studytracker.repository.StudySessionStageRepository;
import lv.gderuki.studytracker.repository.StudyTopicRepository;
import lv.gderuki.studytracker.service.StudySessionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@AutoConfigureRestTestClient
public class StudySessionIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgreSQLContainer = new PostgreSQLContainer("postgres:19.0");

    @Autowired
    private RestTestClient restTestClient;

    @Autowired
    private StudyTopicRepository studyTopicRepository;

    @Autowired
    private StudySessionRepository studySessionRepository;

    @MockitoSpyBean
    private StudySessionStageRepository studySessionStageRepository;

    @Autowired
    private StudySessionService studySessionService;

    @BeforeEach
    public void setup() {
        studySessionStageRepository.deleteAll();
        studySessionRepository.deleteAll();
    }

    @Test
    void contextLoads() {
    }

    @Test
    void shouldPauseResumeAndRestoreStage() {
        var topic = studyTopicRepository.findAll().stream().findFirst().orElseThrow();
        var session = studySessionService.startSession(topic.getId());

        restTestClient.post().uri("/api/sessions/{id}/stage/pause", session.getId())
                .exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.status").isEqualTo("PAUSED")
                .jsonPath("$.calculatedAt").isNotEmpty();

        var pausedStage = studySessionStageRepository.findAll().stream().findFirst().orElseThrow();
        var remaining = pausedStage.remainingTime(Instant.now()).toMillis();
        assertEquals(StudySessionStageStatus.PAUSED, pausedStage.getStatus());
        assertNotNull(pausedStage.getPausedAt());
        restTestClient.get().uri("/api/sessions/{id}/stage", session.getId())
                .exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.status").isEqualTo("PAUSED")
                .jsonPath("$.remainingMillis").isEqualTo(remaining);

        restTestClient.post().uri("/api/sessions/{id}/stage/pause", session.getId())
                .exchange().expectStatus().isEqualTo(HttpStatus.CONFLICT);
        restTestClient.post().uri("/api/sessions/{id}/stage/resume", session.getId())
                .exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.status").isEqualTo("ONGOING");

        var resumedStage = studySessionStageRepository.findAll().stream().findFirst().orElseThrow();
        assertEquals(StudySessionStageStatus.ONGOING, resumedStage.getStatus());
        assertNull(resumedStage.getPausedAt());
        assertTrue(resumedStage.getAccumulatedPause().compareTo(Duration.ZERO) > 0);
        assertTrue(resumedStage.remainingTime(Instant.now()).toMillis() <= remaining);
        restTestClient.post().uri("/api/sessions/{id}/stage/resume", session.getId())
                .exchange().expectStatus().isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void shouldRejectStageCommandsForMissingAndLegacySessions() {
        var topic = studyTopicRepository.findAll().stream().findFirst().orElseThrow();
        var session = studySessionRepository.save(
                new StudySession(null, Instant.now(), null, topic, SessionStatus.STARTED));

        for (var command : List.of("pause", "resume")) {
            restTestClient.post().uri("/api/sessions/-1/stage/{command}", command)
                    .exchange().expectStatus().isNotFound();
            restTestClient.post().uri("/api/sessions/{id}/stage/{command}", session.getId(), command)
                    .exchange().expectStatus().isEqualTo(HttpStatus.CONFLICT);
        }
        assertEquals(0L, studySessionStageRepository.count());
    }

    @Test
    void shouldRejectStageCommandsForCompletedSession() {
        var topic = studyTopicRepository.findAll().stream().findFirst().orElseThrow();
        var session = studySessionService.startSession(topic.getId());
        studySessionService.pauseStage(session.getId());
        var pausedStage = studySessionStageRepository.findAll().stream().findFirst().orElseThrow();
        studySessionService.completeSession(session.getId());
        var activeSession = studySessionService.startSession(topic.getId());

        for (var command : List.of("pause", "resume")) {
            restTestClient.post().uri("/api/sessions/{id}/stage/{command}", session.getId(), command)
                    .exchange().expectStatus().isEqualTo(HttpStatus.CONFLICT);
        }

        var stage = studySessionStageRepository.findById(pausedStage.getId()).orElseThrow();
        assertEquals(StudySessionStageStatus.PAUSED, stage.getStatus());
        assertEquals(pausedStage.getPausedAt(), stage.getPausedAt());
        assertEquals(pausedStage.getAccumulatedPause(), stage.getAccumulatedPause());
        assertEquals(activeSession.getId(), studySessionService.findActiveSession().orElseThrow().getId());
    }

    @Test
    void shouldRejectPausingExpiredStage() {
        var topic = studyTopicRepository.findAll().stream().findFirst().orElseThrow();
        var startedAt = Instant.now().minusSeconds(3600);
        var session = studySessionRepository.save(
                new StudySession(null, startedAt, null, topic, SessionStatus.STARTED));
        var stage = studySessionStageRepository.save(
                new StudySessionStage(session, StudySessionStageType.THEORY, 30, startedAt));

        restTestClient.post().uri("/api/sessions/{id}/stage/pause", session.getId())
                .exchange().expectStatus().isEqualTo(HttpStatus.CONFLICT);

        var loadedStage = studySessionStageRepository.findById(stage.getId()).orElseThrow();
        assertEquals(StudySessionStageStatus.ONGOING, loadedStage.getStatus());
        assertNull(loadedStage.getPausedAt());
        assertEquals(Duration.ZERO, loadedStage.getAccumulatedPause());
    }

    @Test
    void shouldAllowOnlyOneConcurrentPause() throws Exception {
        var topic = studyTopicRepository.findAll().stream().findFirst().orElseThrow();
        var session = studySessionService.startSession(topic.getId());
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        Callable<Integer> pauseStage = () -> {
            ready.countDown();
            if (!start.await(10, TimeUnit.SECONDS)) {
                throw new AssertionError("Timed out waiting to pause stage");
            }
            return restTestClient.post().uri("/api/sessions/{id}/stage/pause", session.getId())
                    .exchange().expectBody().returnResult().getStatus().value();
        };

        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(pauseStage);
            var second = executor.submit(pauseStage);
            try {
                assertTrue(ready.await(10, TimeUnit.SECONDS));
                start.countDown();
                assertEquals(List.of(200, 409), List.of(first.get(30, TimeUnit.SECONDS),
                        second.get(30, TimeUnit.SECONDS)).stream().sorted().toList());
            } finally {
                start.countDown();
                first.cancel(true);
                second.cancel(true);
                executor.shutdownNow();
            }
        }
        var stage = studySessionStageRepository.findAll().stream().findFirst().orElseThrow();
        assertEquals(StudySessionStageStatus.PAUSED, stage.getStatus());
        assertEquals(Duration.ZERO, stage.getAccumulatedPause());
    }

    @Test
    void shouldReturnCurrentStageAndRestorePausedRemainingTime() {
        var topic = studyTopicRepository.findAll().getFirst();
        var session = studySessionService.startSession(topic.getId());

        restTestClient.get().uri("/api/sessions/{id}/stage", session.getId())
                .exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.type").isEqualTo("THEORY")
                .jsonPath("$.status").isEqualTo("ONGOING")
                .jsonPath("$.durationInMinutes").isEqualTo(30)
                .jsonPath("$.remainingMillis").value(value -> {
                    var remaining = ((Number) value).longValue();
                    assertTrue(remaining > 0 && remaining <= 1800000);
                })
                .jsonPath("$.calculatedAt").isNotEmpty();

        var stage = studySessionStageRepository.findAll().getFirst();
        stage.pause(stage.getStartedAt());
        studySessionStageRepository.save(stage);

        restTestClient.get().uri("/api/sessions/{id}/stage", session.getId())
                .exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.status").isEqualTo("PAUSED")
                .jsonPath("$.remainingMillis").isEqualTo(1800000);

        studySessionService.completeSession(session.getId());
        restTestClient.get().uri("/api/sessions/{id}/stage", session.getId())
                .exchange().expectStatus().isNoContent().expectBody().isEmpty();
    }

    @Test
    void shouldReturnNoStageForLegacySessionAndNotFoundForMissingSession() {
        var topic = studyTopicRepository.findAll().getFirst();
        var session = studySessionRepository.save(
                new StudySession(null, Instant.now(), null, topic, SessionStatus.STARTED));
        restTestClient.get().uri("/api/sessions/{id}/stage", session.getId())
                .exchange().expectStatus().isNoContent().expectBody().isEmpty();
        restTestClient.get().uri("/api/sessions/-1/stage")
                .exchange().expectStatus().isNotFound();
    }

    @Test
    void shouldRollBackSessionWhenStageCannotBeSaved() {
        var topic = studyTopicRepository.findAll().stream()
                .findFirst()
                .orElseThrow(() -> new AssertionError("No topic found!"));

        doThrow(new DataIntegrityViolationException("Stage could not be saved"))
                .when(studySessionStageRepository).save(any(StudySessionStage.class));

        assertThrows(DataIntegrityViolationException.class,
                () -> studySessionService.startSession(topic.getId()));

        assertEquals(0L, studySessionRepository.count());
        assertEquals(0L, studySessionStageRepository.count());
    }

    @Test
    void shouldSaveAndLoadStageWithAccumulatedPause() {
        var topic = studyTopicRepository.findAll().stream()
                .filter(t -> t.getIsNiceToHave().equals(false))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No topic found!"));

        var startedAt = Instant.parse("2026-11-29T10:00:00Z");
        var session = studySessionRepository.save(
                new StudySession(null, startedAt, null, topic, SessionStatus.STARTED));
        var stage = new StudySessionStage(session, StudySessionStageType.THEORY, 30, startedAt);

        stage.pause(startedAt.plusSeconds(600));
        stage.resume(startedAt.plusSeconds(1500));
        stage.pause(startedAt.plusSeconds(1800));
        stage.resume(startedAt.plusSeconds(2400));
        var pausedAt = startedAt.plusSeconds(2460);
        stage.pause(pausedAt);

        var savedStage = studySessionStageRepository.save(stage);
        assertNotNull(savedStage.getId());

        var loadedStage = studySessionStageRepository.findById(savedStage.getId())
                .orElseThrow(() -> new AssertionError("Saved stage not found!"));

        assertNotSame(savedStage, loadedStage);
        assertEquals(1L, studySessionStageRepository.count());
        assertEquals(session.getId(), loadedStage.getOwnerSession().getId());
        assertEquals(StudySessionStageType.THEORY, loadedStage.getType());
        assertEquals(30, loadedStage.getDurationInMinutes());
        assertEquals(startedAt, loadedStage.getStartedAt());
        assertEquals(pausedAt, loadedStage.getPausedAt());
        assertEquals(Duration.ofMinutes(25), loadedStage.getAccumulatedPause());
        assertEquals(StudySessionStageStatus.PAUSED, loadedStage.getStatus());
    }

    @Test
    void shouldStartSessionForExistingTopic() {
        var topic = studyTopicRepository.findAll().stream()
                .filter(t -> t.getIsNiceToHave().equals(false))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No topic found!"));

        var response = restTestClient.post()
                .uri("/api/sessions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("topicId", topic.getId()))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isNumber()
                .jsonPath("$.status").isEqualTo("STARTED")
                .jsonPath("$.startTime").isNotEmpty()
                .jsonPath("$.endTime").isEmpty()
                .jsonPath("$.studyTopic.id").isEqualTo(topic.getId())
                .jsonPath("$.studyTopic.title").isEqualTo(topic.getTitle())
                .jsonPath("$.studyTopic.description").isEqualTo(topic.getDescription())
                .jsonPath("$.studyTopic.category").isEqualTo(topic.getCategory())
                .jsonPath("$.studyTopic.niceToHave").isEqualTo(topic.getIsNiceToHave())
                .returnResult();

        var body = response.getResponseBody();
        assertNotNull(body);
        Number sessionId = JsonPath.read(new String(body, StandardCharsets.UTF_8), "$.id");

        var savedSession = studySessionRepository.findById(sessionId.longValue())
                .orElseThrow(() -> new AssertionError("You shouldn't get there!"));

        assertEquals(1L, studySessionRepository.count());
        assertEquals(topic.getId(), savedSession.getTopic().getId());
        assertEquals(SessionStatus.STARTED, savedSession.getStatus());
        assertNotNull(savedSession.getStartTime());
        assertNull(savedSession.getEndTime());
        assertEquals(1L, studySessionStageRepository.count());
        var stage = studySessionStageRepository.findAll().getFirst();
        assertEquals(savedSession.getId(), stage.getOwnerSession().getId());
        assertEquals(StudySessionStageType.THEORY, stage.getType());
        assertEquals(30, stage.getDurationInMinutes());
        assertEquals(StudySessionStageStatus.ONGOING, stage.getStatus());
        assertEquals(savedSession.getStartTime(), stage.getStartedAt());
        assertEquals(Duration.ZERO, stage.getAccumulatedPause());
        assertNull(stage.getPausedAt());
    }

    @Test
    void shouldReturnNotFoundForMissingTopic() {
        final long nonExistentTopicId = -1L;

        assertFalse(studyTopicRepository.existsById(nonExistentTopicId));
        restTestClient.post()
                .uri("/api/sessions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("topicId", nonExistentTopicId))
                .exchange()
                .expectStatus().isNotFound();

        assertEquals(0L, studySessionRepository.count());
        assertEquals(0L, studySessionStageRepository.count());
    }

    @Test
    void shouldRejectStartingSecondActiveSession() {
        var topic = studyTopicRepository.findAll().stream()
                .filter(t -> t.getIsNiceToHave().equals(false))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No topic found!"));

        var firstResponse = restTestClient.post()
                .uri("/api/sessions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("topicId", topic.getId()))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .returnResult();

        restTestClient.post()
                .uri("/api/sessions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("topicId", topic.getId()))
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT);


        assertEquals(1L, studySessionRepository.count());
        var body = firstResponse.getResponseBody();
        assertEquals(1L, studySessionStageRepository.count());
        assertNotNull(body);
        Number sessionId = JsonPath.read(new String(body, StandardCharsets.UTF_8), "$.id");

        var savedSession = studySessionRepository.findById(sessionId.longValue())
                .orElseThrow(() -> new AssertionError("You shouldn't get there!"));

        assertEquals(topic.getId(), savedSession.getTopic().getId());
        assertEquals(SessionStatus.STARTED, savedSession.getStatus());
        assertNotNull(savedSession.getStartTime());
        assertNull(savedSession.getEndTime());
    }

    @Test
    void shouldReturnActiveSession() {
        var topic = studyTopicRepository.findAll().stream()
                .filter(t -> t.getIsNiceToHave().equals(false))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No topic found!"));

        var response = restTestClient.post()
                .uri("/api/sessions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("topicId", topic.getId()))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .returnResult();

        var body = response.getResponseBody();
        assertNotNull(body);
        Number sessionId = JsonPath.read(new String(body, StandardCharsets.UTF_8), "$.id");

        restTestClient.get()
                .uri("/api/sessions/active")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("STARTED")
                .jsonPath("$.studyTopic.id").isEqualTo(topic.getId())
                .jsonPath("$.id").isEqualTo(sessionId.longValue());
    }

    @Test
    void shouldReturnNoContentWhenNoActiveSession() {
        restTestClient.get()
                .uri("/api/sessions/active")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isNoContent()
                .expectBody().isEmpty();
    }

    @Test
    void shouldAllowOnlyOneSessionWhenStartedConcurrently() throws Exception {
        var topic = studyTopicRepository.findAll().stream()
                .findFirst()
                .orElseThrow(() -> new AssertionError("No topic found!"));

        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);

        Callable<Integer> startSession = () -> {
            ready.countDown();
            if (!start.await(10, TimeUnit.SECONDS)) {
                throw new AssertionError("Timed out waiting to start requests");
            }

            return restTestClient.post()
                    .uri("/api/sessions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("topicId", topic.getId()))
                    .exchange()
                    .expectBody()
                    .returnResult()
                    .getStatus().value();
        };

        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(startSession);
            var second = executor.submit(startSession);

            try {
                assertTrue(ready.await(10, TimeUnit.SECONDS), "Request tasks did not become ready");
                start.countDown();

                var statuses = List.of(
                        first.get(30, TimeUnit.SECONDS),
                        second.get(30, TimeUnit.SECONDS));
                assertEquals(List.of(201, 409), statuses.stream().sorted().toList());
            } finally {
                start.countDown();
                first.cancel(true);
                second.cancel(true);
                executor.shutdownNow();
            }
        }

        assertEquals(1L, studySessionRepository.count());
        var activeSession = studySessionRepository.findStudySessionByStatus(SessionStatus.STARTED)
                .orElseThrow(() -> new AssertionError("No active session after concurrent requests"));
        assertEquals(topic.getId(), activeSession.getTopic().getId());
        assertNotNull(activeSession.getStartTime());
        assertNull(activeSession.getEndTime());
        assertEquals(1L, studySessionStageRepository.count());
        assertEquals(activeSession.getId(), studySessionStageRepository.findAll().getFirst().getOwnerSession().getId());
    }

    @Test
    void shouldCompleteStartedSession() {
        var topic = studyTopicRepository.findAll().stream()
                .filter(t -> t.getIsNiceToHave().equals(false))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No topic found!"));

        var response = restTestClient.post()
                .uri("/api/sessions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("topicId", topic.getId()))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .returnResult();

        var body = response.getResponseBody();
        assertNotNull(body);
        Number sessionId = JsonPath.read(new String(body, StandardCharsets.UTF_8), "$.id");

        restTestClient.post()
                .uri("/api/sessions/{sessionId}/complete", sessionId.longValue())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(sessionId.longValue())
                .jsonPath("$.status").isEqualTo("COMPLETED")
                .jsonPath("$.endTime").isNotEmpty();

        var savedSession = studySessionRepository.findById(sessionId.longValue())
                .orElseThrow(() -> new AssertionError("Completed session not found"));

        assertEquals(SessionStatus.COMPLETED, savedSession.getStatus());
        assertNotNull(savedSession.getEndTime());
        assertFalse(savedSession.getEndTime().isBefore(savedSession.getStartTime()));
        assertEquals(1L, studySessionRepository.count());
        assertFalse(studySessionRepository.existsByStatus(SessionStatus.STARTED));
    }

    @Test
    void shouldReturnNotFoundWhenCompletingMissingSession() {
        var topic = studyTopicRepository.findAll().stream()
                .filter(t -> t.getIsNiceToHave().equals(false))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No topic found!"));

        var response = restTestClient.post()
                .uri("/api/sessions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("topicId", topic.getId()))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .returnResult();

        var body = response.getResponseBody();
        assertNotNull(body);
        Number sessionId = JsonPath.read(new String(body, StandardCharsets.UTF_8), "$.id");

        long nonExistentSessionId = -1L;
        assertFalse(studySessionRepository.existsById(nonExistentSessionId));
        restTestClient.post()
                .uri("/api/sessions/{sessionId}/complete", nonExistentSessionId)
                .exchange()
                .expectStatus().isNotFound();

        var savedSession = studySessionRepository.findById(sessionId.longValue())
                .orElseThrow(() -> new AssertionError("Original session not found"));

        assertEquals(SessionStatus.STARTED, savedSession.getStatus());
        assertNull(savedSession.getEndTime());
        assertEquals(1L, studySessionRepository.count());
    }

    @Test
    void shouldRejectCompletingAlreadyCompletedSession() {
        var topic = studyTopicRepository.findAll().stream()
                .filter(t -> t.getIsNiceToHave().equals(false))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No topic found!"));

        var response = restTestClient.post()
                .uri("/api/sessions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("topicId", topic.getId()))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .returnResult();

        var body = response.getResponseBody();
        assertNotNull(body);
        Number sessionId = JsonPath.read(new String(body, StandardCharsets.UTF_8), "$.id");

        restTestClient.post()
                .uri("/api/sessions/{sessionId}/complete", sessionId.longValue())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(sessionId.longValue())
                .jsonPath("$.status").isEqualTo("COMPLETED")
                .jsonPath("$.endTime").isNotEmpty();

        var savedSession = studySessionRepository.findById(sessionId.longValue())
                .orElseThrow(() -> new AssertionError("Completed session not found"));

        assertEquals(SessionStatus.COMPLETED, savedSession.getStatus());

        var originalEndTime = savedSession.getEndTime();
        assertNotNull(originalEndTime);

        restTestClient.post()
                .uri("/api/sessions/{sessionId}/complete", sessionId.longValue())
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT);

        var sessionAfterRepeatedCompletion = studySessionRepository.findById(sessionId.longValue())
                .orElseThrow(() -> new AssertionError("Completed session not found"));

        assertEquals(originalEndTime, sessionAfterRepeatedCompletion.getEndTime());
        assertEquals(SessionStatus.COMPLETED, sessionAfterRepeatedCompletion.getStatus());
        assertEquals(1L, studySessionRepository.count());

        assertFalse(studySessionRepository.existsByStatus(SessionStatus.STARTED));
    }

    @Test
    void shouldAllowStartingNewSessionAfterCompletion() {
        var topic = studyTopicRepository.findAll().stream()
                .filter(t -> t.getIsNiceToHave().equals(false))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No topic found!"));

        var firstResponse = restTestClient.post()
                .uri("/api/sessions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("topicId", topic.getId()))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .returnResult();

        var firstResponseBody = firstResponse.getResponseBody();
        assertNotNull(firstResponseBody);
        Number firstSessionId = JsonPath.read(new String(firstResponseBody, StandardCharsets.UTF_8), "$.id");

        restTestClient.post()
                .uri("/api/sessions/{sessionId}/complete", firstSessionId.longValue())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(firstSessionId.longValue())
                .jsonPath("$.status").isEqualTo("COMPLETED")
                .jsonPath("$.endTime").isNotEmpty();

        var firstSession = studySessionRepository.findById(firstSessionId.longValue())
                .orElseThrow(() -> new AssertionError("Completed session not found"));

        assertEquals(SessionStatus.COMPLETED, firstSession.getStatus());

        var secondResponse = restTestClient.post()
                .uri("/api/sessions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("topicId", topic.getId()))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .returnResult();

        var secondResponseBody = secondResponse.getResponseBody();
        assertNotNull(secondResponseBody);
        Number secondSessionId = JsonPath.read(new String(secondResponseBody, StandardCharsets.UTF_8), "$.id");

        var secondSession = studySessionRepository.findById(secondSessionId.longValue())
                .orElseThrow(() -> new AssertionError("New active session not found"));

        var firstSessionAfterNewStart = studySessionRepository.findById(firstSessionId.longValue())
                .orElseThrow(() -> new AssertionError("Original completed session not found"));

        assertNotEquals(firstSessionId.longValue(), secondSessionId.longValue());
        assertEquals(SessionStatus.COMPLETED, firstSessionAfterNewStart.getStatus());
        assertEquals(firstSession.getEndTime(), firstSessionAfterNewStart.getEndTime());
        assertNull(secondSession.getEndTime());
        assertEquals(topic.getId(), secondSession.getTopic().getId());
        assertEquals(SessionStatus.STARTED, secondSession.getStatus());
        assertEquals(2L, studySessionRepository.count());
    }

}
