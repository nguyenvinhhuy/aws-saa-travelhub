package com.travelhub.backend.common.security;

// Principal for a request with a valid JWT, taken straight from the token claims, no DB query per request.
public record JwtPrincipal(Long userId, String email, String role) {

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}
