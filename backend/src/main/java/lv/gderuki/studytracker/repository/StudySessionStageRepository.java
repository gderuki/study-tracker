package lv.gderuki.studytracker.repository;

import lv.gderuki.studytracker.entity.StudySessionStage;
import lv.gderuki.studytracker.entity.StudySessionStageStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.Optional;
import java.util.List;

public interface StudySessionStageRepository extends JpaRepository<StudySessionStage, Long> {
    Optional<StudySessionStage> findByOwnerSessionIdAndStatusIn(Long sessionId, Collection<StudySessionStageStatus> statuses);

    List<StudySessionStage> findByOwnerSessionIdIn(Collection<Long> sessionIds);
}
