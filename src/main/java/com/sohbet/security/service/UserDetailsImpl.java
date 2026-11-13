
package com.sohbet.security.service;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.sohbet.domain.User;
import com.sohbet.exception.message.ErrorMessage;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class UserDetailsImpl implements UserDetails {

    private static final long serialVersionUID = 1L;

    private final String email;
    private final String password;

    private final Collection<? extends GrantedAuthority> authorities;

    // User entity nesnesini UserDetails nesnesine dönüştürür.
    public static UserDetailsImpl build(User user) {

        Objects.requireNonNull(user, ErrorMessage.User_CANNAT_BE_NULL);

        List<SimpleGrantedAuthority> authorities =
                user.getRoles() == null
                        ? List.of()
                        : user.getRoles()
                                .stream()
                                .filter(Objects::nonNull)
                                .filter(role -> role.getType() != null)
                                .map(role -> new SimpleGrantedAuthority(
                                        role.getType().name()))
                                .toList();

        return new UserDetailsImpl(
                user.getEmail(),
                user.getPassword(),
                authorities
        );
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}
