package userservice.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import userservice.dto.SimpleResponseDTO;
import userservice.User;
import userservice.dto.LoginRequest;
import userservice.dto.UserDto;
import userservice.service.UserService;

@RestController
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public record UserResponse(String username, boolean loggedIn, String token, Long userId) {}

    @GetMapping("/api/user/test")
    public String test() {
        return "If this message is shown, it means login is successful because we didn't set to permit this path.";
    }

    @PostMapping("/api/user/login")
    public ResponseEntity<UserResponse> login(@RequestParam String username, @RequestParam String password, HttpServletRequest request, HttpServletResponse response) {
        try {
            String token = userService.login(username, password, request, response);
            User user = userService.getUser(username);
            Long userId = user.getId();
            return ResponseEntity.ok(new UserResponse(username, true, token, userId));
        } catch (UsernameNotFoundException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    @GetMapping("/api/user/logout")
    public SimpleResponseDTO logout() {
        return SimpleResponseDTO
                .builder()
                .success(true)
                .message("You are successfully logged out")
                .build();
    }

    @PostMapping("/api/user/register")
    public SimpleResponseDTO register(@RequestParam String username, @RequestParam String password) {
        try {
            userService.register(username, password);
            return SimpleResponseDTO
                    .builder()
                    .success(true)
                    .message("Registered successfully")
                    .build();
        } catch (AuthenticationException e) {
            return SimpleResponseDTO
                    .builder()
                    .success(false)
                    .message("There is an error: " + e.getMessage())
                    .build();
        }
    }

    @PostMapping("/api/user/authenticate")
    public ResponseEntity<UserDto> authenticate(@RequestBody LoginRequest request) {
        System.out.println("Authenticating user: " + request.getUsername());
        User user = userService.getUser(request.getUsername());

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UserDto dto = new UserDto(user.getUsername(), user.getRole());
        return ResponseEntity.ok(dto);
    }
}

