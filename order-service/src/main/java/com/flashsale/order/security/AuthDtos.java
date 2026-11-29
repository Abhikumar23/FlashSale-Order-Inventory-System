package com.flashsale.order.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Small request/response classes for login and registration. */
public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 30) String username,
            @NotBlank @Size(min = 6, max = 60) String password) {
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    public record AuthResponse(String token, Long userId, String username, Role role) {
    }
}
