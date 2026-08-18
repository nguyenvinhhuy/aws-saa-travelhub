package com.travelhub.backend.common.security;

import java.text.ParseException;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.stereotype.Service;

import com.travelhub.backend.common.exception.UnauthorizedException;
import com.travelhub.backend.user.domain.User;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class JwtService {

    private final JwtProperties jwtProperties;

    /**
     * Issues a signed access token carrying the user's id, email, and role.
     *
     * @param user the authenticated user
     * @return a compact-serialized, HS256-signed JWT
     */
    public String generateAccessToken(User user) {
        Instant now = Instant.now();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(user.getId().toString())
                .claim("email", user.getEmail())
                .claim("role", user.getRole().name())
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusMillis(jwtProperties.accessTokenTtlMs())))
                .build();

        try {
            SignedJWT signedJWT = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
            signedJWT.sign(new MACSigner(secretBytes()));
            return signedJWT.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException("Failed to sign JWT", e);
        }
    }

    /**
     * Parses a JWT and validates its signature and expiration.
     *
     * @param token the compact-serialized JWT
     * @return the validated claim set
     */
    public JWTClaimsSet parseAndValidate(String token) {
        try {
            SignedJWT signedJWT = SignedJWT.parse(token);
            if (!signedJWT.verify(new MACVerifier(secretBytes()))) {
                throw new UnauthorizedException("Invalid token");
            }
            JWTClaimsSet claims = signedJWT.getJWTClaimsSet();
            if (claims.getExpirationTime() == null || claims.getExpirationTime().before(new Date())) {
                throw new UnauthorizedException("Token expired");
            }
            return claims;
        } catch (ParseException | JOSEException e) {
            throw new UnauthorizedException("Invalid token");
        }
    }

    /**
     * Decodes the base64-encoded HMAC signing secret.
     *
     * @return the raw secret bytes
     */
    private byte[] secretBytes() {
        return Base64.getDecoder().decode(jwtProperties.secret());
    }
}
