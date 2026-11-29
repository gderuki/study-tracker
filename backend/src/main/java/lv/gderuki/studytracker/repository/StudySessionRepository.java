package lv.gderuki.studytracker.repository;

import jakarta.persistence.LockModeType;
import lv.gderuki.studytracker.entity.SessionStatus;
import lv.gderuki.studytracker.entity.StudySession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;

import java.util.Optional;

public interface StudySessionRepository extends JpaRepository<StudySession, Long> {

    boolean existsByStatus(SessionStatus status);

    Optional<StudySession> findStudySessionByStatus(SessionStatus status);

    @EntityGraph(attributePaths = "topic")
    @Query("select session from StudySession session where session.status = :status "
            + "order by case when session.endTime is null then 1 else 0 end, session.endTime desc, session.id desc")
    Slice<StudySession> findByStatus(SessionStatus status, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select session from StudySession session where session.id = :sessionId")
    Optional<StudySession> findByIdForUpdate(Long sessionId);

}
