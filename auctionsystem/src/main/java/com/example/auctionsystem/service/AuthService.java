package com.example.auctionsystem.service;

import com.example.auctionsystem.dto.request.LoginRequest;
import com.example.auctionsystem.dto.request.RegisterRequest;
import com.example.auctionsystem.dto.response.LoginResponse;
import com.example.auctionsystem.dto.response.UserResponse;
import com.example.auctionsystem.entity.User;
import com.example.auctionsystem.entity.RoleName;
import com.example.auctionsystem.entity.Role;
import com.example.auctionsystem.exception.*;
import com.example.auctionsystem.mapper.UserMapper;
import com.example.auctionsystem.repository.UserRepository;
import com.example.auctionsystem.repository.ActivityRepository;
import com.example.auctionsystem.repository.PasswordResetTokenRepository;
import com.example.auctionsystem.repository.RoleRepository;
import com.example.auctionsystem.security.JwtTokenProvider;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.utils.CryptoUtils;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/**
 * Dịch Vụ Xác Thực (Authentication Service)
 * 
 * Chức năng: Quản lý đăng nhập, đăng ký, reset mật khẩu
 * - Đăng ký người dùng mới
 * - Đăng nhập với email/password
 * - Tạo JWT token
 * - Reset mật khẩu
 * 
 * @author System
 * @since 1.0
 */
@Service
@Slf4j
public class AuthService {
    
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailService emailService;
    private final UserMapper userMapper;
    private final ActivityRepository activityRepository;
    private final AppLogger logger = LoggerFactory.getLogger("AuthService");

    @Value("${app.frontend-url:http://localhost:3000}")
    private String frontendUrl;
    
    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            PasswordResetTokenRepository passwordResetTokenRepository,
            EmailService emailService,
            UserMapper userMapper,
            ActivityRepository activityRepository
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.emailService = emailService;
        this.userMapper = userMapper;
        this.activityRepository = activityRepository;
    }
    
    /**
     * Đăng ký người dùng mới
     */
    @Transactional
    public UserResponse register(RegisterRequest request) {
        logger.info("Đăng ký người dùng mới", request.getEmail());
        
        // Kiểm tra email đã tồn tại
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException("Email đã được đăng ký", "User");
        }
        
        // Tạo user mới
        User user = User.builder()
            .email(request.getEmail())
            .passwordHash(passwordEncoder.encode(request.getPassword()))
            .fullName(request.getFullName())
            .isActive(true)
            .isVerified(false)
            .build();
        
        User savedUser = userRepository.save(user);
        
        // Gán role USER mặc định
        Optional<Role> userRole = roleRepository.findByName(RoleName.USER.name());
        if (userRole.isPresent()) {
            savedUser.getRoles().add(userRole.get());
            userRepository.save(savedUser);
        }
        
        logger.info("Đăng ký thành công", savedUser.getId());
        return userMapper.toUserResponse(savedUser);
    }
    
    /**
     * Đăng nhập người dùng
     */
    @Transactional
    public LoginResponse login(LoginRequest request) {
        logger.info("Đăng nhập người dùng", request.getEmail());
        
        // Tìm người dùng
        User user = userRepository.findByEmail(request.getEmail())
            .orElseThrow(() -> new UnauthorizedException("Email hoặc mật khẩu sai", "User"));
        
        // Kiểm tra mật khẩu
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new UnauthorizedException("Email hoặc mật khẩu sai", "User");
        }
        
        // Kiểm tra tài khoản đang hoạt động
        if (!user.getIsActive()) {
            throw new ForbiddenException("Tài khoản đã bị khóa", "User");
        }
        
        // Tạo token
        String token = jwtTokenProvider.generateToken(user.getEmail());
        
        logger.info("Đăng nhập thành công", user.getId());
        
        return LoginResponse.builder()
            .token(token)
            .tokenType("Bearer")
            .user(userMapper.toUserResponse(user))
            .expiresAt(LocalDateTime.now().plus(24, ChronoUnit.HOURS))
            .build();
    }

    /**
     * Thay đổi mật khẩu người dùng
     */
    @Transactional
    public void changePassword(Integer userId, String currentPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));

        // Kiểm tra mật khẩu hiện tại
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new ValidationException("Mật khẩu hiện tại không chính xác.", "Password");
        }

        // Kiểm tra mật khẩu mới không được trùng mật khẩu cũ
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new ValidationException("Mật khẩu mới không được trùng với mật khẩu cũ.", "Password");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        com.example.auctionsystem.entity.Activity activity = com.example.auctionsystem.entity.Activity.builder()
                .user(user)
                .action("CHANGE_PASSWORD")
                .description("User " + user.getFullName() + " changed their password.")
                .build();
        activityRepository.save(activity);

        logger.info("Người dùng {} đã đổi mật khẩu thành công.", userId);
    }

    /**
     * Xử lý yêu cầu quên mật khẩu
     */
    @Transactional
    public void forgotPassword(String email) {
        userRepository.findByEmail(email).ifPresent(user -> {
            String token = CryptoUtils.generateRandomToken(32);
            com.example.auctionsystem.entity.PasswordResetToken resetToken =
                    new com.example.auctionsystem.entity.PasswordResetToken(token, user, LocalDateTime.now().plusHours(1));
            passwordResetTokenRepository.save(resetToken);

            String resetLink = frontendUrl + "/reset-password.html?token=" + token;
            emailService.sendPasswordResetEmail(user.getEmail(), user.getFullName(), resetLink);
            logger.info("Đã gửi email đặt lại mật khẩu cho {}", email);
        });
        // Không báo lỗi nếu không tìm thấy email để bảo mật
    }

    /**
     * Đặt lại mật khẩu bằng token
     */
    @Transactional
    public void resetPassword(String token, String newPassword) {
        com.example.auctionsystem.entity.PasswordResetToken resetToken = passwordResetTokenRepository.findByToken(token)
                .orElseThrow(() -> new ValidationException("Token đặt lại mật khẩu không hợp lệ hoặc đã hết hạn.", "Token"));

        // Kiểm tra token hết hạn
        if (resetToken.getExpiryDate().isBefore(LocalDateTime.now())) {
            passwordResetTokenRepository.delete(resetToken);
            throw new ValidationException("Token đặt lại mật khẩu không hợp lệ hoặc đã hết hạn.", "Token");
        }

        User user = resetToken.getUser();

        // Kiểm tra mật khẩu mới không được trùng mật khẩu cũ
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new ValidationException("Mật khẩu mới không được trùng với mật khẩu cũ.", "Password");
        }

        // Cập nhật mật khẩu mới
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        // Xóa token sau khi đã sử dụng
        passwordResetTokenRepository.delete(resetToken);

        logger.info("Người dùng {} đã đặt lại mật khẩu thành công.", user.getId());
    }
}
