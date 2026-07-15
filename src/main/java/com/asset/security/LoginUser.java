package com.asset.security;

import java.util.Collection;
import java.util.Collections;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

@Getter
public class LoginUser implements UserDetails {
    private final Long userId;

    private final String username;

    private final String realName;

    private final Collection<? extends GrantedAuthority> authorities;

    public LoginUser(Long userId, String username, String realName, Collection<? extends GrantedAuthority> authorities) {
        this.userId = userId;
        this.username = username;
        this.realName = realName;
        this.authorities = authorities == null ? Collections.emptyList() : authorities;
    }

    @Override
    public String getPassword() {
        return null;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }
}
