package videoservice.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import videoservice.repository.LikeRepository;
import videoservice.service.LikeService;

@RestController
@RequiredArgsConstructor
public class LikeController {

    @Autowired
    private LikeService likeService;

    @GetMapping("/api/likes/get-like-status")
    public boolean getLikeStatus(@RequestParam Long id, @RequestParam Long videoId) {
        return likeService.existsLike(videoId, id);
    }
}
