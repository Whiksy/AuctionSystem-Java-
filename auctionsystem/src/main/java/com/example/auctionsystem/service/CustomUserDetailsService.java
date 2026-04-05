package com.example.auctionsystem.service;

import com.example.auctionsystem.entity.User;
import com.example.auctionsystem.repository.UserRepository;
import com.example.auctionsystem.exception.NotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.stream.Collectors;

/**
 * Dịch Vụ Tải Thông Tin Người Dùng Tùy Chỉnh
 * 
 * Chức năng: Tải thông tin người dùng từ database cho Spring Security
 * - Tìm người dùng từ email/username
 * - Lấy danh sách roles
 * - Kiểm tra trạng thái tài khoản
 * 
 * @author System
 * @since 1.0
 */
@Service
@Slf4j
public class CustomUserDetailsService implements UserDetailsService {
    
    private final UserRepository userRepository;
    
    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }
    
    /**
     * Tải thông tin UserDetails từ username/email
     */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        try {
            User user = userRepository.findByEmail(username)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng: " + username, "User"));
            
            return org.springframework.security.core.userdetails.User.builder()
                .username(user.getEmail())
                // FIX LỖI: Google OAuth2 không có mật khẩu (null) sẽ gây crash Spring Security
                .password(user.getPasswordHash() != null ? user.getPasswordHash() : "")
                .authorities(getAuthorities(user))
                .accountExpired(false)
                .accountLocked(!user.getIsActive())
                .credentialsExpired(false)
                .disabled(!user.getIsActive())
                .build();
        } catch (NotFoundException e) {
            log.error("Lỗi tải UserDetails", e);
            throw new UsernameNotFoundException("Không tìm thấy người dùng", e);
        }
    }
    
    /**
     * Lấy danh sách authorities (roles) từ User
     */
    private Collection<? extends GrantedAuthority> getAuthorities(User user) {
        return user.getRoles().stream()
            .map(role -> new SimpleGrantedAuthority("ROLE_" + role.getName()))
            .collect(Collectors.toList());
    }
}
