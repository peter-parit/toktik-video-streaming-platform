package videoservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import videoservice.Comment;
import videoservice.DTO.CommentBody;
import videoservice.Video;
import videoservice.repository.CommentRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Service
public class CommentService {

    @Autowired
    private CommentRepository commentRepository;
    @Autowired
    private VideoService videoService;

    public String saveComment(Long videoId, String username, String comment,  LocalDateTime uploadTime) {
        Video video = videoService.getVideoById(videoId);
        commentRepository.save(new Comment(videoId, username, comment, uploadTime));
        return video.getUsername();
    }

    public List<CommentBody> getAllComments(Long videoId) {
        List<Comment> comments = commentRepository.findByVideoIdOrderByUploadTime(videoId);
        return comments.stream()
                .map(comment -> new CommentBody(
                        comment.getUsername(),
                        comment.getComment(),
                        comment.getUploadTime()))
                .collect(Collectors.toList());
    }
}
