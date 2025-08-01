package videoservice.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class CommentBody {
    private String author;
    private String text;
    private LocalDateTime uploadTime;
}
