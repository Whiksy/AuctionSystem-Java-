package com.example.auctionsystem.security;

import com.example.auctionsystem.repository.UserRepository;
import com.example.auctionsystem.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Tiện Ích Bảo Mật (Security Utils)
 * 
 * Chức năng: Hỗ trợ trích xuất thông tin từ JWT token
 * - Lấy ID người dùng hiện tại
 * - Lấy email người dùng hiện tại
 * - Lấy thông tin từ Authentication
 * 
 * @author System
 * @since 1.0
 */
@Component
public class SecurityUtils {
    
    private final UserRepository userRepository;
    
    public SecurityUtils(UserRepository userRepository) {
        this.userRepository = userRepository;
    }
    
    /**
     * Lấy ID người dùng từ JWT token
     */
    public Integer getCurrentUserId() {
        String email = getCurrentUserEmail();
        return userRepository.findByEmail(email)
            .map(user -> user.getId())
            .orElseThrow(() -> new UnauthorizedException("Không tìm thấy người dùng", "User"));
    }
    
    /**
     * Lấy email người dùng từ JWT token
     */
    public String getCurrentUserEmail() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new UnauthorizedException("Người dùng chưa xác thực", "User");
        }
        
        return authentication.getName();
    }
    
    /**
     * Kiểm tra người dùng đã xác thực
     */
    public boolean isAuthenticated() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.isAuthenticated();
    }
}
