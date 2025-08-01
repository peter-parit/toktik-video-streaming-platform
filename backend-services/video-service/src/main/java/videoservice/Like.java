package videoservice;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@Table(name = "likes")
@NoArgsConstructor
public class Like {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column
    private Long videoId;

    @Column
    private Long userId;

    public Like(Long videoId, Long userId) {
        this.videoId = videoId;
        this.userId = userId;
    }
}
