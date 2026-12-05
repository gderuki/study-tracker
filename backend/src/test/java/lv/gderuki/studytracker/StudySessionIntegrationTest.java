package lv.gderuki.studytracker;

import com.jayway.jsonpath.JsonPath;
import lv.gderuki.studytracker.dto.TopicStatisticsResponseDto;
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

    private Long currentStageId(Long sessionId) {
        return studySessionService.findCurrentStage(sessionId).orElseThrow().id();
    }

    @Test
    void contextLoads() {
    }

    @Test
    void shouldPersistChecklistProgressAndRejectInvalidUpdates() {
        var response = restTestClient.get().uri("/api/checklist").exchange()
                .expectStatus().isOk().expectBody(String.class).returnResult().getResponseBody();
        List<Map<String, Object>> items = JsonPath.read(response, "$");
        assertEquals(177, items.size());
        var parentIds = items.stream().map(item -> item.get("parentId"))
                .filter(java.util.Objects::nonNull).map(Object::toString).toList();
        var leaf = items.stream().filter(item -> !parentIds.contains(item.get("id").toString())).findFirst().orElseThrow();
        var id = leaf.get("id");
        try {
            restTestClient.put().uri("/api/checklist/" + id).contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("completed", true)).exchange().expectStatus().isNoContent();
            restTestClient.put().uri("/api/checklist/" + id).contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("completed", true)).exchange().expectStatus().isNoContent();
            restTestClient.get().uri("/api/checklist").exchange().expectStatus().isOk()
                    .expectBody().jsonPath("$[?(@.id == " + id + ")].completed").value(value ->
                            assertEquals(List.of(true), value));
            restTestClient.put().uri("/api/checklist/" + id).contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of()).exchange().expectStatus().isBadRequest();
            restTestClient.put().uri("/api/checklist/" + parentIds.getFirst()).contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("completed", true)).exchange().expectStatus().isNotFound();
            restTestClient.put().uri("/api/checklist/999999").contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("completed", true)).exchange().expectStatus().isNotFound();
        } finally {
            restTestClient.put().uri("/api/checklist/" + id).contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("completed", false)).exchange().expectStatus().isNoContent();
        }
    }

    @Test
    void shouldReturnZeroStatisticsAndExcludeTestTopicsByDefault() {
        var topic = studyTopicRepository.findAll().stream().filter(t -> !t.isTestTopic()).findFirst().orElseThrow();
        studySessionService.startSession(topic.getId());

        var topics = restTestClient.get().uri("/api/statistics/topics")
                .exchange().expectStatus().isOk().expectBody(TopicStatisticsResponseDto[].class)
                .returnResult().getResponseBody();
        assertNotNull(topics);
        assertEquals(studyTopicRepository.findAll().stream().filter(t -> !t.isTestTopic()).count(), topics.length);
        for (var statistics : topics) {
            assertFalse(statistics.testTopic());
            assertEquals(0, statistics.completedSessions());
            assertEquals(0, statistics.incompleteSessions());
            assertEquals(0, statistics.activeMillis());
        }

        var withTests = restTestClient.get().uri("/api/statistics/topics?includeTestTopics=true")
                .exchange().expectStatus().isOk().expectBody(TopicStatisticsResponseDto[].class)
                .returnResult().getResponseBody();
        assertNotNull(withTests);
        assertEquals(studyTopicRepository.count(), withTests.length);
        assertEquals(1, java.util.Arrays.stream(withTests).filter(TopicStatisticsResponseDto::testTopic).count());
        restTestClient.get().uri("/api/statistics/topics?includeTestTopics=invalid")
                .exchange().expectStatus().isBadRequest();
    }

    @Test
    void shouldAggregateKnownSessionsAndKeepIncompleteSessionsSeparate() {
        var topic = studyTopicRepository.findAll().stream().filter(t -> !t.isTestTopic()).findFirst().orElseThrow();
        var testTopic = studyTopicRepository.findAll().stream().filter(t -> t.isTestTopic()).findFirst().orElseThrow();
        var start = Instant.parse("2026-11-29T10:00:00Z");
        var known = studySessionRepository.save(new StudySession(null, start, start.plusSeconds(420), topic, SessionStatus.COMPLETED));
        var theory = new StudySessionStage(known, StudySessionStageType.THEORY, 1800, start);
        theory.pause(start.plusSeconds(60));
        theory.resume(start.plusSeconds(120));
        theory.complete(start.plusSeconds(300));
        var practice = new StudySessionStage(known, StudySessionStageType.PRACTICE, 3600, start.plusSeconds(300));
        practice.complete(start.plusSeconds(420));
        studySessionStageRepository.saveAll(List.of(theory, practice));

        var incomplete = studySessionRepository.save(new StudySession(null, start, start.plusSeconds(120), topic, SessionStatus.COMPLETED));
        var knownTheory = new StudySessionStage(incomplete, StudySessionStageType.THEORY, 1800, start);
        knownTheory.complete(start.plusSeconds(60));
        var unknownPractice = new StudySessionStage(incomplete, StudySessionStageType.PRACTICE, 3600, start.plusSeconds(60));
        studySessionStageRepository.saveAll(List.of(knownTheory, unknownPractice));
        studySessionRepository.save(new StudySession(null, start, null, topic, SessionStatus.COMPLETED));
        var testSession = studySessionRepository.save(new StudySession(null, start, start.plusSeconds(10), testTopic, SessionStatus.COMPLETED));
        var testStage = new StudySessionStage(testSession, StudySessionStageType.THEORY, 3, start);
        testStage.complete(start.plusSeconds(10));
        studySessionStageRepository.save(testStage);
        studySessionService.startSession(topic.getId());

        var topics = restTestClient.get().uri("/api/statistics/topics")
                .exchange().expectStatus().isOk().expectBody(TopicStatisticsResponseDto[].class)
                .returnResult().getResponseBody();
        assertNotNull(topics);
        var statistics = java.util.Arrays.stream(topics).filter(t -> t.topicId().equals(topic.getId())).findFirst().orElseThrow();
        assertEquals(topic.getId(), topics[0].topicId());
        assertEquals(3, statistics.completedSessions());
        assertEquals(2, statistics.incompleteSessions());
        assertEquals(360000, statistics.activeMillis());
        assertEquals(240000, statistics.theoryMillis());
        assertEquals(120000, statistics.practiceMillis());
        assertEquals(0, statistics.interviewMillis());
        assertEquals(statistics.activeMillis(), theory.activeTime().orElseThrow().toMillis() + practice.activeTime().orElseThrow().toMillis());

        var withTests = restTestClient.get().uri("/api/statistics/topics?includeTestTopics=true")
                .exchange().expectStatus().isOk().expectBody(TopicStatisticsResponseDto[].class)
                .returnResult().getResponseBody();
        assertNotNull(withTests);
        var testStatistics = java.util.Arrays.stream(withTests).filter(t -> t.testTopic()).findFirst().orElseThrow();
        assertEquals(1, testStatistics.completedSessions());
        assertEquals(3000, testStatistics.activeMillis());
        assertEquals(3000, testStatistics.theoryMillis());
    }

    @Test
    void shouldReturnEmptyHistoryWithoutActiveSession() {
        var topic = studyTopicRepository.findAll().stream()
                .filter(t -> t.getStageDurationSeconds() == null).findFirst().orElseThrow();
        studySessionService.startSession(topic.getId());

        restTestClient.get().uri("/api/sessions/history")
                .exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.content").isEmpty()
                .jsonPath("$.page").isEqualTo(0)
                .jsonPath("$.hasNext").isEqualTo(false);
        restTestClient.get().uri("/api/sessions/history?page=-1")
                .exchange().expectStatus().isBadRequest();
        restTestClient.get().uri("/api/sessions/history?page=invalid")
                .exchange().expectStatus().isBadRequest();
    }

    @Test
    void shouldReturnHistoryWithActiveTimeWithoutPausesAndWaiting() {
        var topic = studyTopicRepository.findAll().stream()
                .filter(t -> t.getStageDurationSeconds() == null).findFirst().orElseThrow();
        var start = Instant.parse("2026-11-29T10:00:00Z");
        var session = new StudySession(null, start, null, topic, SessionStatus.STARTED);
        session.completeSession(start.plusSeconds(10120));
        session = studySessionRepository.save(session);
        var theory = new StudySessionStage(session, StudySessionStageType.THEORY, 1800, start);
        theory.pause(start.plusSeconds(600));
        theory.resume(start.plusSeconds(1200));
        theory.complete(start.plusSeconds(1500));
        var practice = new StudySessionStage(session, StudySessionStageType.PRACTICE, 3600, start.plusSeconds(1500));
        practice.complete(start.plusSeconds(8700));
        var interview = new StudySessionStage(session, StudySessionStageType.INTERVIEW, 1800, start.plusSeconds(10000));
        interview.complete(start.plusSeconds(10120));
        studySessionStageRepository.saveAll(List.of(interview, practice, theory));

        restTestClient.get().uri("/api/sessions/history")
                .exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.content.length()").isEqualTo(1)
                .jsonPath("$.content[0].id").isEqualTo(session.getId())
                .jsonPath("$.content[0].topicTitle").isEqualTo(topic.getTitle())
                .jsonPath("$.content[0].startTime").isEqualTo(start.toString())
                .jsonPath("$.content[0].endTime").isEqualTo(start.plusSeconds(10120).toString())
                .jsonPath("$.content[0].activeMillis").isEqualTo(4620000)
                .jsonPath("$.content[0].stages[0].type").isEqualTo("THEORY")
                .jsonPath("$.content[0].stages[0].activeMillis").isEqualTo(900000)
                .jsonPath("$.content[0].stages[1].type").isEqualTo("PRACTICE")
                .jsonPath("$.content[0].stages[1].activeMillis").isEqualTo(3600000)
                .jsonPath("$.content[0].stages[2].type").isEqualTo("INTERVIEW")
                .jsonPath("$.content[0].stages[2].activeMillis").isEqualTo(120000);
    }

    @Test
    void shouldReturnUnknownTimeForLegacyHistory() {
        var topic = studyTopicRepository.findAll().stream()
                .filter(t -> t.getStageDurationSeconds() == null).findFirst().orElseThrow();
        var start = Instant.parse("2026-11-29T10:00:00Z");
        var legacy = studySessionRepository.save(new StudySession(null, start, start.plusSeconds(3600), topic, SessionStatus.COMPLETED));
        var incomplete = studySessionRepository.save(new StudySession(null, start, start.plusSeconds(7200), topic, SessionStatus.COMPLETED));
        var withoutEndTime = studySessionRepository.save(new StudySession(null, start, null, topic, SessionStatus.COMPLETED));
        studySessionStageRepository.save(new StudySessionStage(incomplete, StudySessionStageType.THEORY, 1800, start));

        restTestClient.get().uri("/api/sessions/history")
                .exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.content[0].id").isEqualTo(incomplete.getId())
                .jsonPath("$.content[0].activeMillis").isEmpty()
                .jsonPath("$.content[0].stages[0].activeMillis").isEmpty()
                .jsonPath("$.content[1].id").isEqualTo(legacy.getId())
                .jsonPath("$.content[1].activeMillis").isEmpty()
                .jsonPath("$.content[1].stages").isEmpty()
                .jsonPath("$.content[2].id").isEqualTo(withoutEndTime.getId())
                .jsonPath("$.content[2].endTime").isEmpty();
    }

    @Test
    void shouldReturnHistoryPagesInStableDescendingOrder() {
        var topic = studyTopicRepository.findAll().stream()
                .filter(t -> t.getStageDurationSeconds() == null).findFirst().orElseThrow();
        var start = Instant.parse("2026-11-29T10:00:00Z");
        var ids = new java.util.ArrayList<Long>();
        for (var i = 0; i < 22; i++) {
            var session = studySessionRepository.save(new StudySession(null, start, start.plusSeconds(3600), topic, SessionStatus.COMPLETED));
            ids.add(session.getId());
        }

        restTestClient.get().uri("/api/sessions/history")
                .exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.content.length()").isEqualTo(20)
                .jsonPath("$.content[0].id").isEqualTo(ids.getLast())
                .jsonPath("$.content[19].id").isEqualTo(ids.get(2))
                .jsonPath("$.hasNext").isEqualTo(true);
        restTestClient.get().uri("/api/sessions/history?page=1")
                .exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.content.length()").isEqualTo(2)
                .jsonPath("$.content[0].id").isEqualTo(ids.get(1))
                .jsonPath("$.content[1].id").isEqualTo(ids.getFirst())
                .jsonPath("$.hasNext").isEqualTo(false);
        restTestClient.get().uri("/api/sessions/history?page=2")
                .exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.content").isEmpty();
    }

    @Test
    void shouldUseThreeSecondsForEveryStageOfTimerTestTopic() {
        var topic = studyTopicRepository.findAll().stream()
                .filter(t -> "Проверка таймера".equals(t.getTitle()))
                .findFirst().orElseThrow();
        var session = studySessionService.startSession(topic.getId());

        for (var type : List.of(StudySessionStageType.THEORY, StudySessionStageType.PRACTICE,
                StudySessionStageType.INTERVIEW)) {
            var stage = studySessionService.findCurrentStage(session.getId()).orElseThrow();
            assertEquals(type, stage.type());
            assertEquals(3, stage.durationInSeconds());
            assertTrue(stage.remainingMillis() > 0 && stage.remainingMillis() <= 3000);
            restTestClient.get().uri("/api/sessions/{id}/stage", session.getId())
                    .exchange().expectStatus().isOk().expectBody()
                    .jsonPath("$.durationInSeconds").isEqualTo(3);
            if (type != StudySessionStageType.INTERVIEW) {
                studySessionService.startNextStage(session.getId(), stage.id());
            }
        }
        assertEquals(3L, studySessionStageRepository.count());
        for (var stage : studySessionStageRepository.findAll()) {
            assertEquals(3, stage.getDurationInSeconds());
        }
    }

    @Test
    void shouldAdvanceThroughStagesAndCompleteSession() {
        var topic = studyTopicRepository.findAll().stream().filter(t -> t.getStageDurationSeconds() == null).findFirst().orElseThrow();
        var session = studySessionService.startSession(topic.getId());
        var theoryId = currentStageId(session.getId());
        studySessionService.pauseStage(session.getId(), theoryId);

        restTestClient.post().uri("/api/sessions/{id}/stage/next?stageId={stageId}", session.getId(), theoryId)
                .exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.type").isEqualTo("PRACTICE")
                .jsonPath("$.status").isEqualTo("ONGOING")
                .jsonPath("$.durationInSeconds").isEqualTo(3600)
                .jsonPath("$.remainingMillis").isEqualTo(3600000);

        var theory = studySessionStageRepository.findById(theoryId).orElseThrow();
        assertEquals(StudySessionStageStatus.COMPLETED, theory.getStatus());
        assertNotNull(theory.getCompletedAt());
        assertNull(theory.getPausedAt());
        var practiceId = currentStageId(session.getId());
        var practice = studySessionStageRepository.findById(practiceId).orElseThrow();
        assertEquals(theory.getCompletedAt(), practice.getStartedAt());
        restTestClient.get().uri("/api/sessions/{id}/stage", session.getId())
                .exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.id").isEqualTo(practiceId)
                .jsonPath("$.type").isEqualTo("PRACTICE");

        for (var command : List.of("next", "pause", "resume")) {
            restTestClient.post().uri("/api/sessions/{id}/stage/{command}?stageId={stageId}",
                            session.getId(), command, theoryId)
                    .exchange().expectStatus().isEqualTo(HttpStatus.CONFLICT);
        }
        assertEquals(practiceId, currentStageId(session.getId()));
        assertEquals(2L, studySessionStageRepository.count());

        restTestClient.post().uri("/api/sessions/{id}/stage/next?stageId={stageId}", session.getId(), practiceId)
                .exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.type").isEqualTo("INTERVIEW")
                .jsonPath("$.durationInSeconds").isEqualTo(1800)
                .jsonPath("$.remainingMillis").isEqualTo(1800000);
        var interviewId = currentStageId(session.getId());
        restTestClient.post().uri("/api/sessions/{id}/stage/next?stageId={stageId}", session.getId(), interviewId)
                .exchange().expectStatus().isEqualTo(HttpStatus.CONFLICT);

        restTestClient.post().uri("/api/sessions/{id}/complete", session.getId())
                .exchange().expectStatus().isOk();
        assertEquals(3L, studySessionStageRepository.count());
        var completedSession = studySessionRepository.findById(session.getId()).orElseThrow();
        var interview = studySessionStageRepository.findById(interviewId).orElseThrow();
        assertEquals(completedSession.getEndTime(), interview.getCompletedAt());
        for (var stage : studySessionStageRepository.findAll()) {
            assertEquals(StudySessionStageStatus.COMPLETED, stage.getStatus());
            assertNotNull(stage.getCompletedAt());
        }
        restTestClient.get().uri("/api/sessions/{id}/stage", session.getId())
                .exchange().expectStatus().isNoContent();
        restTestClient.post().uri("/api/sessions/{id}/stage/next?stageId={stageId}", session.getId(), interviewId)
                .exchange().expectStatus().isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void shouldWaitForManualTransitionAfterExpiration() {
        var topic = studyTopicRepository.findAll().stream().filter(t -> t.getStageDurationSeconds() == null).findFirst().orElseThrow();
        var startedAt = Instant.now().minusSeconds(7200);
        var session = studySessionRepository.save(
                new StudySession(null, startedAt, null, topic, SessionStatus.STARTED));
        var theory = studySessionStageRepository.save(
                new StudySessionStage(session, StudySessionStageType.THEORY, 1800, startedAt));

        restTestClient.get().uri("/api/sessions/{id}/stage", session.getId())
                .exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.type").isEqualTo("THEORY")
                .jsonPath("$.remainingMillis").isEqualTo(0);
        assertEquals(1L, studySessionStageRepository.count());

        var beforeTransition = Instant.now();
        var practice = studySessionService.startNextStage(session.getId(), theory.getId());
        var loadedPractice = studySessionStageRepository.findById(practice.id()).orElseThrow();
        assertFalse(loadedPractice.getStartedAt().isBefore(beforeTransition.minusMillis(1)));
        assertEquals(3600000, practice.remainingMillis());
    }

    @Test
    void shouldRollBackTransitionWhenNextStageCannotBeSaved() {
        var topic = studyTopicRepository.findAll().stream().filter(t -> t.getStageDurationSeconds() == null).findFirst().orElseThrow();
        var session = studySessionService.startSession(topic.getId());
        var theoryId = currentStageId(session.getId());
        studySessionService.pauseStage(session.getId(), theoryId);
        var pausedTheory = studySessionStageRepository.findById(theoryId).orElseThrow();
        doThrow(new DataIntegrityViolationException("Stage could not be saved"))
                .when(studySessionStageRepository).save(any(StudySessionStage.class));

        assertThrows(DataIntegrityViolationException.class,
                () -> studySessionService.startNextStage(session.getId(), theoryId));

        var theory = studySessionStageRepository.findById(theoryId).orElseThrow();
        assertEquals(StudySessionStageStatus.PAUSED, theory.getStatus());
        assertEquals(pausedTheory.getPausedAt(), theory.getPausedAt());
        assertEquals(pausedTheory.getAccumulatedPause(), theory.getAccumulatedPause());
        assertNull(theory.getCompletedAt());
        assertEquals(1L, studySessionStageRepository.count());
    }

    @Test
    void shouldAllowOnlyOneConcurrentTransition() throws Exception {
        var topic = studyTopicRepository.findAll().stream().filter(t -> t.getStageDurationSeconds() == null).findFirst().orElseThrow();
        var session = studySessionService.startSession(topic.getId());
        var theoryId = currentStageId(session.getId());
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        Callable<Integer> nextStage = () -> {
            ready.countDown();
            if (!start.await(10, TimeUnit.SECONDS)) {
                throw new AssertionError("Timed out waiting to advance stage");
            }
            return restTestClient.post().uri("/api/sessions/{id}/stage/next?stageId={stageId}", session.getId(), theoryId)
                    .exchange().expectBody().returnResult().getStatus().value();
        };

        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(nextStage);
            var second = executor.submit(nextStage);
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
        assertEquals(2L, studySessionStageRepository.count());
        assertEquals(StudySessionStageType.PRACTICE,
                studySessionService.findCurrentStage(session.getId()).orElseThrow().type());
    }

    @Test
    void shouldPauseResumeAndRestoreStage() {
        var topic = studyTopicRepository.findAll().stream().filter(t -> t.getStageDurationSeconds() == null).findFirst().orElseThrow();
        var session = studySessionService.startSession(topic.getId());

        restTestClient.post().uri("/api/sessions/{id}/stage/pause?stageId={stageId}", session.getId(), currentStageId(session.getId()))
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

        restTestClient.post().uri("/api/sessions/{id}/stage/pause?stageId={stageId}", session.getId(), currentStageId(session.getId()))
                .exchange().expectStatus().isEqualTo(HttpStatus.CONFLICT);
        restTestClient.post().uri("/api/sessions/{id}/stage/resume?stageId={stageId}", session.getId(), currentStageId(session.getId()))
                .exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.status").isEqualTo("ONGOING");

        var resumedStage = studySessionStageRepository.findAll().stream().findFirst().orElseThrow();
        assertEquals(StudySessionStageStatus.ONGOING, resumedStage.getStatus());
        assertNull(resumedStage.getPausedAt());
        assertTrue(resumedStage.getAccumulatedPause().compareTo(Duration.ZERO) > 0);
        assertTrue(resumedStage.remainingTime(Instant.now()).toMillis() <= remaining);
        restTestClient.post().uri("/api/sessions/{id}/stage/resume?stageId={stageId}", session.getId(), currentStageId(session.getId()))
                .exchange().expectStatus().isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void shouldRejectStageCommandsForMissingAndLegacySessions() {
        var topic = studyTopicRepository.findAll().stream().filter(t -> t.getStageDurationSeconds() == null).findFirst().orElseThrow();
        var session = studySessionRepository.save(
                new StudySession(null, Instant.now(), null, topic, SessionStatus.STARTED));

        for (var command : List.of("pause", "resume")) {
            restTestClient.post().uri("/api/sessions/-1/stage/{command}?stageId=-1", command)
                    .exchange().expectStatus().isNotFound();
            restTestClient.post().uri("/api/sessions/{id}/stage/{command}?stageId=-1", session.getId(), command)
                    .exchange().expectStatus().isEqualTo(HttpStatus.CONFLICT);
        }
        assertEquals(0L, studySessionStageRepository.count());
    }

    @Test
    void shouldRejectStageCommandsForCompletedSession() {
        var topic = studyTopicRepository.findAll().stream().filter(t -> t.getStageDurationSeconds() == null).findFirst().orElseThrow();
        var session = studySessionService.startSession(topic.getId());
        studySessionService.pauseStage(session.getId(), currentStageId(session.getId()));
        var pausedStage = studySessionStageRepository.findAll().stream().findFirst().orElseThrow();
        studySessionService.completeSession(session.getId());
        var activeSession = studySessionService.startSession(topic.getId());

        for (var command : List.of("pause", "resume")) {
            restTestClient.post().uri("/api/sessions/{id}/stage/{command}?stageId=-1", session.getId(), command)
                    .exchange().expectStatus().isEqualTo(HttpStatus.CONFLICT);
        }

        var stage = studySessionStageRepository.findById(pausedStage.getId()).orElseThrow();
        assertEquals(StudySessionStageStatus.COMPLETED, stage.getStatus());
        assertNull(stage.getPausedAt());
        assertNotNull(stage.getCompletedAt());
        assertTrue(stage.getAccumulatedPause().compareTo(pausedStage.getAccumulatedPause()) >= 0);
        assertEquals(activeSession.getId(), studySessionService.findActiveSession().orElseThrow().getId());
    }

    @Test
    void shouldRejectPausingExpiredStage() {
        var topic = studyTopicRepository.findAll().stream().filter(t -> t.getStageDurationSeconds() == null).findFirst().orElseThrow();
        var startedAt = Instant.now().minusSeconds(3600);
        var session = studySessionRepository.save(
                new StudySession(null, startedAt, null, topic, SessionStatus.STARTED));
        var stage = studySessionStageRepository.save(
                new StudySessionStage(session, StudySessionStageType.THEORY, 1800, startedAt));

        restTestClient.post().uri("/api/sessions/{id}/stage/pause?stageId={stageId}", session.getId(), currentStageId(session.getId()))
                .exchange().expectStatus().isEqualTo(HttpStatus.CONFLICT);

        var loadedStage = studySessionStageRepository.findById(stage.getId()).orElseThrow();
        assertEquals(StudySessionStageStatus.ONGOING, loadedStage.getStatus());
        assertNull(loadedStage.getPausedAt());
        assertEquals(Duration.ZERO, loadedStage.getAccumulatedPause());
    }

    @Test
    void shouldAllowOnlyOneConcurrentPause() throws Exception {
        var topic = studyTopicRepository.findAll().stream().filter(t -> t.getStageDurationSeconds() == null).findFirst().orElseThrow();
        var session = studySessionService.startSession(topic.getId());
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        Callable<Integer> pauseStage = () -> {
            ready.countDown();
            if (!start.await(10, TimeUnit.SECONDS)) {
                throw new AssertionError("Timed out waiting to pause stage");
            }
            return restTestClient.post().uri("/api/sessions/{id}/stage/pause?stageId={stageId}", session.getId(), currentStageId(session.getId()))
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
        var topic = studyTopicRepository.findAll().stream().filter(t -> t.getStageDurationSeconds() == null).findFirst().orElseThrow();
        var session = studySessionService.startSession(topic.getId());

        restTestClient.get().uri("/api/sessions/{id}/stage", session.getId())
                .exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.type").isEqualTo("THEORY")
                .jsonPath("$.status").isEqualTo("ONGOING")
                .jsonPath("$.durationInSeconds").isEqualTo(1800)
                .jsonPath("$.remainingMillis").value(value -> {
                    var remaining = ((Number) value).longValue();
                    assertTrue(remaining > 0 && remaining <= 1800000);
                })
                .jsonPath("$.calculatedAt").isNotEmpty();

        var stage = studySessionStageRepository.findAll().stream().findFirst().orElseThrow();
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
        var topic = studyTopicRepository.findAll().stream().filter(t -> t.getStageDurationSeconds() == null).findFirst().orElseThrow();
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
        var stage = new StudySessionStage(session, StudySessionStageType.THEORY, 1800, startedAt);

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
        assertEquals(1800, loadedStage.getDurationInSeconds());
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
        var stage = studySessionStageRepository.findAll().stream().findFirst().orElseThrow();
        assertEquals(savedSession.getId(), stage.getOwnerSession().getId());
        assertEquals(StudySessionStageType.THEORY, stage.getType());
        assertEquals(1800, stage.getDurationInSeconds());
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
        assertEquals(activeSession.getId(), studySessionStageRepository.findAll().stream().findFirst().orElseThrow().getOwnerSession().getId());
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
