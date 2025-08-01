package videoservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import videoservice.Like;

import java.util.List;
import java.util.Optional;

@Repository
public interface LikeRepository extends JpaRepository<Like,Integer> {
    List<Long> getUserIdByVideoId(Long videoId);

    List<Long> getLikeByVideoId(Long videoId);

    boolean existsByVideoIdAndUserId(Long videoId, Long userId);

    Optional<Like> findByVideoIdAndUserId(Long videoId, Long userId);
}
