package lv.gderuki.studytracker.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/checklist")
public class StudyChecklistController {
    private final JdbcClient jdbc;

    public record Item(long id, long topicId, Long parentId, String title, boolean optional, boolean completed) {}
    public record Completion(Boolean completed) {}

    @GetMapping
    public List<Item> findAll() {
        return jdbc.sql("SELECT id, topic_id, parent_id, title, optional, completed FROM study_checklist_item ORDER BY id")
                .query((rs, row) -> new Item(rs.getLong("id"), rs.getLong("topic_id"),
                        rs.getObject("parent_id", Long.class), rs.getString("title"),
                        rs.getBoolean("optional"), rs.getBoolean("completed")))
                .list();
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void complete(@PathVariable long id, @RequestBody Completion request) {
        if (request.completed() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "completed is required");
        }
        int updated = jdbc.sql("""
                UPDATE study_checklist_item SET completed = :completed
                WHERE id = :id AND NOT EXISTS
                    (SELECT 1 FROM study_checklist_item child WHERE child.parent_id = :id)
                """).param("id", id).param("completed", request.completed()).update();
        if (updated == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Checklist leaf not found");
        }
    }
}
