package videoservice;

import lombok.Data;
import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import lombok.Setter;
import software.amazon.awssdk.annotations.NotNull;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Entity
@Data
@Table(name = "video")
@NoArgsConstructor
public class Video {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(nullable = false)
    private String username;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String objectKey;

    @Column(nullable = false)
    @NotNull
    private String status;

    @Column(nullable = false)
    private LocalDateTime uploadTime;

    @Setter
    @Column
    private String m3u8Key;

    @Setter
    @Column
    private String thumbnailKey;

    @Setter
    @Column
    private String convertedKey;

    @Setter
    @Column
    private Long viewCount;

    @Setter
    @Column
    private Long likeCount;

    public Video(String username, String title, String objectKey, String status) {
        this.username = username;
        this.title = title;
        this.objectKey = objectKey;
        this.status = status;
        this.uploadTime = LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        this.viewCount = 0L;
        this.likeCount = 0L;
    }
}
