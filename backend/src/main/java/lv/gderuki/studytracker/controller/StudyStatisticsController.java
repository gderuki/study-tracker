package lv.gderuki.studytracker.controller;

import lombok.RequiredArgsConstructor;
import lv.gderuki.studytracker.dto.TopicStatisticsResponseDto;
import lv.gderuki.studytracker.service.StudyStatisticsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/statistics/topics")
public class StudyStatisticsController {

    private final StudyStatisticsService studyStatisticsService;

    @GetMapping
    public List<TopicStatisticsResponseDto> getTopicStatistics(@RequestParam(defaultValue = "false") boolean includeTestTopics) {
        return studyStatisticsService.findTopicStatistics(includeTestTopics);
    }
}
