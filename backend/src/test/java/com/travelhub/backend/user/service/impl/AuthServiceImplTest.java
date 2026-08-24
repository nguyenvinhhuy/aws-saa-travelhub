package com.travelhub.backend.user.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.travelhub.backend.common.exception.ConflictException;
import com.travelhub.backend.common.exception.UnauthorizedException;
import com.travelhub.backend.common.security.AppUserPrincipal;
import com.travelhub.backend.common.security.JwtProperties;
import com.travelhub.backend.common.security.JwtService;
import com.travelhub.backend.user.domain.RefreshToken;
import com.travelhub.backend.user.domain.User;
import com.travelhub.backend.user.domain.UserRole;
import com.travelhub.backend.user.dto.request.LoginRequest;
import com.travelhub.backend.user.dto.request.RefreshRequest;
import com.travelhub.backend.user.dto.request.RegisterRequest;
import com.travelhub.backend.user.dto.response.AuthResponse;
import com.travelhub.backend.user.repository.RefreshTokenRepository;
import com.travelhub.backend.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtService jwtService;

    private JwtProperties jwtProperties;
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        jwtProperties = new JwtProperties("dGVzdC1zZWNyZXQ=", 900_000L, 604_800_000L);
        authService = new AuthServiceImpl(
                userRepository, refreshTokenRepository, passwordEncoder, authenticationManager, jwtService,
                jwtProperties);
    }

    private User buildUser(Long id) {
        User user = new User();
        user.setId(id);
        user.setEmail("user@example.com");
        user.setPasswordHash("hashed");
        user.setFullName("Test User");
        user.setRole(UserRole.USER);
        return user;
    }

    @Test
    void register_createsUserAndIssuesTokens() {
        RegisterRequest request = new RegisterRequest("user@example.com", "password123", "Test User");
        when(userRepository.existsByEmail("user@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashed");
        when(jwtService.generateAccessToken(any(User.class))).thenReturn("access-token");

        AuthResponse response = authService.register(request);

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresInMs()).isEqualTo(900_000L);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getEmail()).isEqualTo("user@example.com");
        assertThat(userCaptor.getValue().getPasswordHash()).isEqualTo("hashed");
        assertThat(userCaptor.getValue().getRole()).isEqualTo(UserRole.USER);

        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void register_emailAlreadyInUse_throwsConflict() {
        RegisterRequest request = new RegisterRequest("user@example.com", "password123", "Test User");
        when(userRepository.existsByEmail("user@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request)).isInstanceOf(ConflictException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void login_validCredentials_issuesTokens() {
        User user = buildUser(1L);
        AppUserPrincipal principal = new AppUserPrincipal(user);
        Authentication authentication = mock(Authentication.class);
        when(authentication.getPrincipal()).thenReturn(principal);
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(user)).thenReturn("access-token");

        AuthResponse response = authService.login(new LoginRequest("user@example.com", "password123"));

        assertThat(response.accessToken()).isEqualTo("access-token");
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void login_userVanishedAfterAuthentication_throwsUnauthorized() {
        User user = buildUser(1L);
        AppUserPrincipal principal = new AppUserPrincipal(user);
        Authentication authentication = mock(Authentication.class);
        when(authentication.getPrincipal()).thenReturn(principal);
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("user@example.com", "password123")))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void refresh_validToken_rotatesAndIssuesNewTokens() {
        User user = buildUser(1L);
        RefreshToken existing = new RefreshToken();
        existing.setUser(user);
        existing.setTokenHash("old-hash");
        existing.setExpiresAt(Instant.now().plusSeconds(3600));
        existing.setRevoked(false);
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(existing));
        when(jwtService.generateAccessToken(user)).thenReturn("access-token");

        AuthResponse response = authService.refresh(new RefreshRequest("raw-refresh-token"));

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(existing.isRevoked()).isTrue();
        // Rotation saves the now-revoked old token, then issueTokens saves the newly-issued one.
        verify(refreshTokenRepository, times(2)).save(any(RefreshToken.class));
    }

    @Test
    void refresh_unknownToken_throwsUnauthorized() {
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.refresh(new RefreshRequest("bogus")))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void refresh_revokedToken_throwsUnauthorized() {
        RefreshToken existing = new RefreshToken();
        existing.setUser(buildUser(1L));
        existing.setExpiresAt(Instant.now().plusSeconds(3600));
        existing.setRevoked(true);
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> authService.refresh(new RefreshRequest("raw")))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void refresh_expiredToken_throwsUnauthorized() {
        RefreshToken existing = new RefreshToken();
        existing.setUser(buildUser(1L));
        existing.setExpiresAt(Instant.now().minusSeconds(3600));
        existing.setRevoked(false);
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> authService.refresh(new RefreshRequest("raw")))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void logout_existingToken_revokesIt() {
        RefreshToken existing = new RefreshToken();
        existing.setUser(buildUser(1L));
        existing.setRevoked(false);
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(existing));

        authService.logout(new RefreshRequest("raw"));

        assertThat(existing.isRevoked()).isTrue();
        verify(refreshTokenRepository).save(existing);
    }

    @Test
    void logout_unknownToken_doesNothing() {
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        authService.logout(new RefreshRequest("bogus"));

        verify(refreshTokenRepository, never()).save(any());
    }
}
