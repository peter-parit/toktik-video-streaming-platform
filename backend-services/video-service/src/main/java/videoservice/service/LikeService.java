package videoservice.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import videoservice.Like;
import videoservice.repository.LikeRepository;

import java.util.Optional;

@RequiredArgsConstructor
@Service
public class LikeService {

    @Autowired
    private LikeRepository likeRepository;

    @Transactional
    public void updateLikes(Long videoId, Long userId) {
        Optional<Like> existingLike = likeRepository.findByVideoIdAndUserId(videoId, userId);
        if (existingLike.isPresent()) {
            likeRepository.delete(existingLike.get());
        } else {
            Like newLike = new Like();
            newLike.setVideoId(videoId);
            newLike.setUserId(userId);
            likeRepository.save(newLike);
        }
    }


    public boolean existsLike(Long videoId, Long userId) {
        return likeRepository.existsByVideoIdAndUserId(videoId, userId);
    }
}
