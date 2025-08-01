package userservice.whoami;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import userservice.User;
import userservice.repository.UserRepository;

@RestController
public class WhoamiController {

    private final UserRepository userRepository;

    public WhoamiController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/api/user/whoami")
    public WhoamiDTO whoami() {
        try {
            Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            if (principal instanceof org.springframework.security.core.userdetails.User user) {
                User u = userRepository.findFirstByUsername(user.getUsername());

                return WhoamiDTO.builder()
                        .loggedIn(true)
                        .name(u.getUsername())
                        .role(u.getRole())
                        .username(u.getUsername())
                        .userId(u.getId())
                        .build();
            }
        } catch (Exception ignored) {
        }
        return WhoamiDTO.builder()
                .loggedIn(false)
                .build();
    }

}
