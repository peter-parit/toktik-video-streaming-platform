package userservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
public class UserDto {
    @Getter
    private String username;
    @Getter
    private String role;
}
