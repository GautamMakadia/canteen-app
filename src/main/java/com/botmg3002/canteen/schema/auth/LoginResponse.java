package com.botmg3002.canteen.schema.auth;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        Long userId,
        String role) {
}
