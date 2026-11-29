package lv.gderuki.studytracker.repository;

import lv.gderuki.studytracker.entity.StudySessionStage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudySessionStageRepository extends JpaRepository<StudySessionStage, Long> {
}
