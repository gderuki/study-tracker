package lv.gderuki.studytracker.service;

import lombok.RequiredArgsConstructor;
import lv.gderuki.studytracker.dto.TopicStatisticsResponseDto;
import lv.gderuki.studytracker.repository.StudyStatisticsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StudyStatisticsService {

    private final StudyStatisticsRepository studyStatisticsRepository;

    @Transactional(readOnly = true)
    public List<TopicStatisticsResponseDto> findTopicStatistics(boolean includeTestTopics) {
        return studyStatisticsRepository.findTopicStatistics(includeTestTopics).stream()
                .map(row -> new TopicStatisticsResponseDto(row.getTopicId(), row.getTopicTitle(), row.getTestTopic(),
                        row.getCompletedSessions(), row.getIncompleteSessions(), row.getActiveMillis(),
                        row.getTheoryMillis(), row.getPracticeMillis(), row.getInterviewMillis()))
                .toList();
    }
}
