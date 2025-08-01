package videoservice;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Data
@Table(name = "comments")
@NoArgsConstructor
public class Comment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column
    private Long videoId;

    @Column
    private String username;

    @Column
    private String comment;

    @Column
    private LocalDateTime uploadTime;

    public Comment(Long videoId, String username, String comment,  LocalDateTime uploadTime) {
        this.videoId = videoId;
        this.username = username;
        this.comment = comment;
        this.uploadTime = uploadTime;
    }
}
