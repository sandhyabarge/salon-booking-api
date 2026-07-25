package com.app.salon.auth;

import com.app.salon.user.Role;
import com.app.salon.user.UserAccount;
import jakarta.validation.constraints.*;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Email @Size(max = 320) String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotBlank @Size(max = 120) String displayName,
            @NotNull Role role) {}

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}

    public record AuthResponse(
            String token, String tokenType, long expiresInMs, UserResponse user) {}

    public record UserResponse(Long id, String email, String displayName, Role role) {
        public static UserResponse from(UserAccount user) {
            return new UserResponse(
                    user.getId(), user.getEmail(), user.getDisplayName(), user.getRole());
        }
    }
}
