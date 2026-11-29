package lv.gderuki.studytracker.repository;

import lv.gderuki.studytracker.entity.StudySessionStage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface StudySessionStageRepository extends JpaRepository<StudySessionStage, Long> {
    Optional<StudySessionStage> findFirstByOwnerSessionIdOrderByIdDesc(Long sessionId);
}
