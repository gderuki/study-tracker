package lv.gderuki.studytracker.controller;

import lombok.RequiredArgsConstructor;
import lv.gderuki.studytracker.dto.StudySessionHistoryPageDto;
import lv.gderuki.studytracker.service.StudySessionHistoryService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/sessions/history")
public class StudySessionHistoryController {

    private final StudySessionHistoryService studySessionHistoryService;

    @GetMapping
    public StudySessionHistoryPageDto getHistory(@RequestParam(defaultValue = "0") int page) {
        if (page < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must not be negative");
        }
        return studySessionHistoryService.findHistory(page);
    }
}
