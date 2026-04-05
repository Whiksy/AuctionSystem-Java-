package com.example.auctionsystem.security;

import com.example.auctionsystem.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;

public class CustomOAuth2User implements OAuth2User {

    private final OAuth2User oauth2User;
    private final User dbUser;

    public CustomOAuth2User(OAuth2User oauth2User, User dbUser) {
        this.oauth2User = oauth2User;
        this.dbUser = dbUser;
    }

    @Override
    public Map<String, Object> getAttributes() {
        return oauth2User.getAttributes();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return dbUser.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.getName()))
                .collect(Collectors.toList());
    }

    @Override
    public String getName() {
        // Trả về email thay vì ID của Google để JWT Provider có thể tạo Token bằng Email
        return dbUser.getEmail(); 
    }

    public User getDbUser() { return dbUser; }
}