package com.travelhub.backend.user.dto.response;

public record AuthResponse(String accessToken, String refreshToken, String tokenType, long expiresInMs) {
}
