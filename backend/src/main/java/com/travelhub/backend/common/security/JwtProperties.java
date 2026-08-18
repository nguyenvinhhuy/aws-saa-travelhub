package com.travelhub.backend.common.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

// Uses @ConfigurationProperties instead of @Value, since @Value does not bind to a Lombok-generated constructor.
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, long accessTokenTtlMs, long refreshTokenTtlMs) {
}
