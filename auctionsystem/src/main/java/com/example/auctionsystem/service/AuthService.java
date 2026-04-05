package com.example.auctionsystem.service;

import com.example.auctionsystem.dto.request.LoginRequest;
import com.example.auctionsystem.dto.request.VerifyOtpRequest;
import com.example.auctionsystem.dto.request.RegisterRequest;
import com.example.auctionsystem.dto.response.LoginResponse;
import com.example.auctionsystem.dto.response.UserResponse;
import com.example.auctionsystem.entity.User;
import com.example.auctionsystem.entity.Wallet;
import com.example.auctionsystem.entity.RoleName;
import com.example.auctionsystem.entity.Role;
import com.example.auctionsystem.exception.*;
import com.example.auctionsystem.mapper.UserMapper;
import com.example.auctionsystem.repository.UserRepository;
import com.example.auctionsystem.repository.WalletRepository;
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
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.stream.Collectors;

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
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailService emailService;
    private final UserMapper userMapper;
    private final ActivityRepository activityRepository;
    private final FileUploadService fileUploadService;
    private final OtpService otpService;
    private final AppLogger logger = LoggerFactory.getLogger("AuthService");

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            WalletRepository walletRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            PasswordResetTokenRepository passwordResetTokenRepository,
            EmailService emailService,
            UserMapper userMapper,
            ActivityRepository activityRepository,
            FileUploadService fileUploadService,
            OtpService otpService
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.walletRepository = walletRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.emailService = emailService;
        this.userMapper = userMapper;
        this.activityRepository = activityRepository;
        this.fileUploadService = fileUploadService;
        this.otpService = otpService;
    }
    
    /**
     * Đăng ký người dùng mới
     */
    @Transactional
    public void register(RegisterRequest request) {
        logger.info("Đăng ký người dùng mới", request.getEmail());
        
        // Kiểm tra email đã tồn tại
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException("Email đã được đăng ký", "User");
        }

        // Thêm: Kiểm tra số điện thoại đã tồn tại
        if (request.getPhone() != null && !request.getPhone().trim().isEmpty()) {
            if (userRepository.existsByPhone(request.getPhone().trim())) {
                throw new ConflictException("Số điện thoại này đã được sử dụng cho tài khoản khác.", "User");
            }
        }

        // Xác định vai trò đăng ký, mặc định là USER nếu không được cung cấp hoặc không hợp lệ
        String requestedRoleName = (request.getRole() != null && !request.getRole().isEmpty())
                ? request.getRole().toUpperCase()
                : RoleName.USER.name();

        Role userRole = roleRepository.findByName(requestedRoleName)
                .orElseThrow(() -> new NotFoundException("Vai trò '" + requestedRoleName + "' không tồn tại.", "Role"));

        // Thêm: Xử lý và chuyển đổi avatar từ Base64
        byte[] avatarBytes = null;
        if (request.getAvatar() != null && !request.getAvatar().isEmpty()) {
            // Chuỗi Base64 có thể có hoặc không có tiền tố "data:image/jpeg;base64,"
            String[] parts = request.getAvatar().split(",");
            String base64Data = (parts.length > 1) ? parts[1] : parts[0];
            avatarBytes = fileUploadService.convertFromBase64(base64Data);
        }

        // Tạo user mới
        User user = User.builder()
            .email(request.getEmail())
            .passwordHash(passwordEncoder.encode(request.getPassword()))
            .fullName(request.getFullName())
            .isActive(true)
            .isVerified(false) // Sẽ là false cho đến khi xác thực OTP
            .phone((request.getPhone() != null && !request.getPhone().trim().isEmpty()) ? request.getPhone().trim() : null) // Chống lỗi UNIQUE Database với chuỗi rỗng
            .address(request.getAddress() != null ? request.getAddress().trim() : null) // Thêm địa chỉ
            .avatar(avatarBytes) // Sửa lại để lưu dạng byte[]
            .build();

        // Gán vai trò trước khi lưu
        user.addRole(userRole);

        User savedUser = userRepository.save(user);
        
        // TẠO VÍ MỚI CHO NGƯỜI DÙNG
        Wallet wallet = Wallet.builder().user(savedUser).build();
        walletRepository.save(wallet);

        // Gửi OTP xác thực tài khoản
        otpService.generateAndSendOtp(savedUser, OtpService.OtpAction.REGISTRATION);
        userRepository.save(savedUser); // Tường minh lưu OTP vào Database

        logger.info("Đăng ký thành công", savedUser.getId());
    }

    /**
     * Gửi lại mã OTP xác thực đăng ký
     */
    @Transactional
    public void resendRegistrationOtp(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản với email này.", "User"));
        
        if (user.getIsVerified()) {
            throw new ConflictException("Tài khoản này đã được xác thực rồi. Vui lòng đăng nhập.", "User");
        }
        otpService.generateAndSendOtp(user, OtpService.OtpAction.REGISTRATION);
        userRepository.save(user); // Tường minh lưu OTP mới vào Database
    }

    /**
     * Xác thực mã OTP khi đăng ký
     */
    @Transactional
    public void verifyRegistration(VerifyOtpRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản với email này.", "User"));
        
        if (user.getIsVerified()) {
            throw new ConflictException("Tài khoản này đã được xác thực rồi.", "User");
        }

        otpService.verifyOtp(user, request.getOtp());

        user.setIsVerified(true);
        otpService.clearOtp(user); // Xóa OTP sau khi xác thực thành công
        userRepository.save(user);
        logger.info("Xác thực tài khoản thành công cho user {}", user.getId());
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

        // THÊM: Kiểm tra tài khoản đã xác thực OTP chưa
        if (!user.getIsVerified()) {
            throw new ForbiddenException("Tài khoản chưa được xác thực. Vui lòng kiểm tra email để lấy mã OTP.", "User");
        }
        
        // Tạo token
        String token = jwtTokenProvider.generateToken(user.getEmail());
        
        logger.info("Đăng nhập thành công", user.getId());
        
        UserResponse userResponse = userMapper.toUserResponse(user);
        // Bổ sung map thủ công role sang chuỗi do Mapper không tự động convert
        if (userResponse.getRoles() == null || userResponse.getRoles().isEmpty()) {
            if (user.getRoles() != null) {
                userResponse.setRoles(user.getRoles().stream()
                        .map(Role::getName)
                        .collect(Collectors.toSet()));
            }
        }
        
        return LoginResponse.builder()
            .token(token)
            .tokenType("Bearer")
            .user(userResponse)
            .expiresAt(LocalDateTime.now().plus(24, ChronoUnit.HOURS))
            .build();
    }

    /**
     * Gửi OTP yêu cầu đổi mật khẩu
     */
    @Transactional
    public void requestPasswordChange(Integer userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));
        
        otpService.generateAndSendOtp(user, OtpService.OtpAction.CHANGE_PASSWORD);
        userRepository.save(user);
        logger.info("Người dùng {} yêu cầu đổi mật khẩu, đã gửi OTP.", userId);
    }

    /**
     * Thay đổi mật khẩu người dùng
     */
    @Transactional
    public void changePassword(Integer userId, String currentPassword, String newPassword, String otp) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));

        otpService.verifyOtp(user, otp);

        // Kiểm tra mật khẩu hiện tại
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new ValidationException("Mật khẩu hiện tại không chính xác.", "Password");
        }

        // Kiểm tra mật khẩu mới không được trùng mật khẩu cũ
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new ValidationException("Mật khẩu mới không được trùng với mật khẩu cũ.", "Password");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        otpService.clearOtp(user);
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

            // Tự động lấy Domain/IP hiện tại mà client đang gọi API tới (vd: https://thaidev.net)
            String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
            
            // Dự phòng cho môi trường Dev: Tránh tạo link cổng 3000 nếu dùng React/Vue dev server
            if (baseUrl.contains("localhost:3000")) {
                baseUrl = "http://localhost:8080";
            }
            String resetLink = baseUrl + "/?resetToken=" + token;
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
