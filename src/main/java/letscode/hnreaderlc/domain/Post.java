package letscode.hnreaderlc.domain;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.time.Instant;

@Entity
@Table(name = "posts")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Post {

    @Id
    private Integer id;

    @Column(columnDefinition = "TEXT")
    private String text;

    @Column(name = "by")
    private String by;

    private Integer score;

    private Long time;

    @Column(columnDefinition = "TEXT")
    private String title;

    private String type;

    private String url;

    private Integer parent;

    private Integer descendants;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
