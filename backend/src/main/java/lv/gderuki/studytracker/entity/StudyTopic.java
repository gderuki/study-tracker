package lv.gderuki.studytracker.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.*;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@ToString(onlyExplicitlyIncluded = true)
public class StudyTopic {
    @ToString.Include
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ToString.Include
    private String title;
    private String description;
    private String category;
    private Boolean isNiceToHave;
    @Column(name = "stage_duration_seconds")
    private Integer stageDurationSeconds;
    @Column(name = "is_test_topic", nullable = false)
    private boolean testTopic;

    public StudyTopic(Long id, String title, String description, String category, Boolean isNiceToHave) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.category = category;
        this.isNiceToHave = isNiceToHave;
    }
}
