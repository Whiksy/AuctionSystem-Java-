package com.example.auctionsystem.controller;

import com.example.auctionsystem.dto.request.ChangePasswordRequest;
import com.example.auctionsystem.dto.request.ForgotPasswordRequest;
import com.example.auctionsystem.dto.request.LoginRequest;
import com.example.auctionsystem.dto.request.ResetPasswordRequest;
import com.example.auctionsystem.dto.request.RegisterRequest;
import com.example.auctionsystem.dto.response.LoginResponse;
import com.example.auctionsystem.dto.response.UserResponse;
import com.example.auctionsystem.service.AuthService;
import com.example.auctionsystem.service.UserService;
import com.example.auctionsystem.security.SecurityUtils;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

/**
 * API Ðiều Khiển Xác Thực (Auth Controller)
 * 
 * Điểm cuối (Endpoints):
 * - POST /api/auth/register - Đăng ký tài khoản mới
 * - POST /api/auth/login - Đăng nhập
 * - POST /api/auth/logout - Đăng xuất
 * - GET /api/auth/me - Lấy thông tin người dùng hiện tại
 * - POST /api/auth/change-password - Đổi mật khẩu
 * - POST /api/auth/forgot-password - Yêu cầu reset mật khẩu
 * - POST /api/auth/reset-password - Đặt lại mật khẩu mới
 * 
 * @author System
 * @since 1.0
 */
@RestController
@RequestMapping("/api/auth")
@Slf4j
public class AuthController {
    
    private final AuthService authService;
    private final UserService userService;
    private final SecurityUtils securityUtils;
    private final AppLogger logger = LoggerFactory.getLogger("AuthController");
    
    public AuthController(AuthService authService, UserService userService, SecurityUtils securityUtils) {
        this.authService = authService;
        this.userService = userService;
        this.securityUtils = securityUtils;
    }
    
    /**
     * Đăng ký tài khoản mới
     * POST /api/auth/register
     */
    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        logger.info("Đăng ký tài khoản mới", request.getEmail());
        UserResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    
    /**
     * Đăng nhập
     * POST /api/auth/login
     */
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        logger.info("Đăng nhập", request.getEmail());
        LoginResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }
    
    /**
     * Đăng xuất
     * POST /api/auth/logout
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        SecurityContextHolder.clearContext();
        logger.info("Đăng xuất thành công");
        return ResponseEntity.noContent().build();
    }
    
    /**
     * Lấy thông tin người dùng hiện tại
     * GET /api/auth/me
     */
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UserResponse> getCurrentUser() {
        Integer userId = securityUtils.getCurrentUserId();
        logger.info("Lấy thông tin người dùng hiện tại", userId);
        UserResponse user = userService.getUserProfile(userId);
        return ResponseEntity.ok(user);
    }

    /**
     * Đổi mật khẩu
     * POST /api/auth/change-password
     */
    @PostMapping("/change-password")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        Integer userId = securityUtils.getCurrentUserId();
        logger.info("Người dùng yêu cầu đổi mật khẩu", userId);
        authService.changePassword(userId, request.getCurrentPassword(), request.getNewPassword());
        return ResponseEntity.noContent().build();
    }

    /**
     * Yêu cầu đặt lại mật khẩu
     * POST /api/auth/forgot-password
     */
    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        logger.info("Yêu cầu đặt lại mật khẩu cho email", request.getEmail());
        authService.forgotPassword(request.getEmail());
        // Luôn trả về 204 để tránh lộ thông tin email có tồn tại hay không
        return ResponseEntity.noContent().build();
    }

    /**
     * Đặt lại mật khẩu mới bằng token
     * POST /api/auth/reset-password
     */
    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        logger.info("Thực hiện đặt lại mật khẩu bằng token");
        authService.resetPassword(request.getToken(), request.getNewPassword());
        return ResponseEntity.noContent().build();
    }
}
