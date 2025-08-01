package userservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
public class LoginRequest {
    @Getter
    private String username;
    @Getter
    private String password;

}