package lv.gderuki.studytracker.repository;

import jakarta.persistence.LockModeType;
import lv.gderuki.studytracker.entity.SessionStatus;
import lv.gderuki.studytracker.entity.StudySession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface StudySessionRepository extends JpaRepository<StudySession, Long> {

    boolean existsByStatus(SessionStatus status);

    Optional<StudySession> findStudySessionByStatus(SessionStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select session from StudySession session where session.id = :sessionId")
    Optional<StudySession> findByIdForUpdate(Long sessionId);

}
