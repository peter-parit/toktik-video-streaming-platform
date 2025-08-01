package videoservice.repository;

import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import videoservice.DTO.RetrievedVideoDTO;
import videoservice.Video;

import java.util.List;

@Repository
public interface VideoRepository extends JpaRepository<Video,Integer> {

//    @Query("SELECT count(1) FROM Video WHERE username='admin' AND title='test 3'")
//    int countOneByUsernameAndTitle(String username, String title);

    Video getVideoByUsernameAndTitle(String username, String title);

    Video getVideoByObjectKey(String videoKey);

    @Query("SELECT new videoservice.DTO.RetrievedVideoDTO(v.id, v.title, v.thumbnailKey, v.m3u8Key, v.username, v.uploadTime, v.viewCount, v.likeCount) FROM Video v WHERE v.status = 'Published'")
    List<RetrievedVideoDTO> findAllProcessedVideos();

    @Query("SELECT v FROM Video v WHERE v.status = 'Published'")
    List<Video> getAllProcessedVideos();

    List<Video> findVideosByUsername(String username);

    Video getVideoById(Long id);

    @Modifying
    @Transactional
    @Query("UPDATE Video v SET v.viewCount = v.viewCount + 1 WHERE v.id = :videoId")
    void incrementViewCountById(Long videoId);

    @Modifying
    @Transactional
    @Query("UPDATE Video v SET v.likeCount = v.likeCount + 1 WHERE v.id = :videoId")
    void incrementLikeCountById(Long videoId);

    @Modifying
    @Transactional
    @Query("UPDATE Video v SET v.likeCount = v.likeCount - 1 WHERE v.id = :videoId AND v.likeCount > 0")
    void decrementLikeCountById(Long videoId);
}
