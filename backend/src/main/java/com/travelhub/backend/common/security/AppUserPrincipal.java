package com.travelhub.backend.common.security;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.travelhub.backend.user.domain.User;

import lombok.Getter;

// Used only for the /login flow — unlike JwtPrincipal, which backs already-authenticated requests.
@Getter
public class AppUserPrincipal implements UserDetails {

    private final Long userId;
    private final String email;
    private final String passwordHash;
    private final Collection<? extends GrantedAuthority> authorities;

    /**
     * Wraps a user entity as a Spring Security {@link UserDetails}.
     *
     * @param user the user entity
     */
    public AppUserPrincipal(User user) {
        this.userId = user.getId();
        this.email = user.getEmail();
        this.passwordHash = user.getPasswordHash();
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
    }

    /**
     * Returns the stored password hash, used by {@code AuthenticationManager} to verify credentials.
     *
     * @return the password hash
     */
    @Override
    public String getPassword() {
        return passwordHash;
    }

    /**
     * Returns the user's email, used by Spring Security as the username.
     *
     * @return the user's email
     */
    @Override
    public String getUsername() {
        return email;
    }

    /**
     * Returns the granted authorities derived from the user's role.
     *
     * @return the granted authorities
     */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }
}
