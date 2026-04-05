package com.example.auctionsystem.service;

import com.example.auctionsystem.entity.Role;
import com.example.auctionsystem.entity.RoleName;
import com.example.auctionsystem.entity.User;
import com.example.auctionsystem.entity.Wallet;
import com.example.auctionsystem.repository.RoleRepository;
import com.example.auctionsystem.repository.UserRepository;
import com.example.auctionsystem.repository.WalletRepository;
import com.example.auctionsystem.security.CustomOAuth2User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.Random;

@Service
@Slf4j
public class OAuth2LoginService extends DefaultOAuth2UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    public OAuth2LoginService(UserRepository userRepository, 
                              RoleRepository roleRepository, 
                              WalletRepository walletRepository, 
                              @Lazy PasswordEncoder passwordEncoder, 
                              EmailService emailService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.walletRepository = walletRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    @Override
    @Transactional
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oAuth2User = super.loadUser(userRequest);

        String email = oAuth2User.getAttribute("email");
        String name = oAuth2User.getAttribute("name");
        String googleId = oAuth2User.getAttribute("sub"); // Google lưu ID dưới trường 'sub'

        if (email == null || email.isEmpty()) {
            throw new OAuth2AuthenticationException("Không tìm thấy email từ nhà cung cấp OAuth2");
        }

        Optional<User> userOptional = userRepository.findByEmail(email);
        User user;

        if (userOptional.isPresent()) {
            user = userOptional.get();
            if (user.getGoogleId() == null) {
                user.setGoogleId(googleId);
            }
            if (!user.getIsVerified()) {
                user.setIsVerified(true);
            }
            user = userRepository.save(user);
            log.info("Đã liên kết tài khoản Google cho User: {}", email);
        } else {
            Role userRole = roleRepository.findByName(RoleName.USER.name())
                    .orElseThrow(() -> new RuntimeException("Lỗi cấu hình Role"));

            // Sinh mật khẩu ngẫu nhiên 8 chữ số
            StringBuilder sb = new StringBuilder();
            Random random = new Random();
            for (int i = 0; i < 8; i++) {
                sb.append(random.nextInt(10));
            }
            String randomPassword = sb.toString();

            user = User.builder()
                    .email(email)
                    .fullName(name)
                    .googleId(googleId)
                    .passwordHash(passwordEncoder.encode(randomPassword))
                    .isActive(true)
                    .isVerified(true)
                    .build();

            user.addRole(userRole);
            user = userRepository.save(user);

            walletRepository.save(Wallet.builder().user(user).build());
            
            // Gửi email thông báo mật khẩu mặc định cho người dùng
            String emailContent = "<div style=\"font-family: Arial, sans-serif; padding: 20px; line-height: 1.6; max-width: 600px; border: 1px solid #ddd; border-radius: 8px;\">"
                    + "<h2 style=\"color: #28a745;\">Chào " + name + ",</h2>"
                    + "<p>Tài khoản AuctionPro của bạn đã được tạo thành công thông qua liên kết Google.</p>"
                    + "<p>Để có thể đăng nhập bằng <strong>Email/Mật khẩu</strong> truyền thống vào lần sau, hệ thống đã cấp cho bạn mật khẩu mặc định là: <strong style=\"font-size: 20px; color: #d9534f; letter-spacing: 2px;\">" + randomPassword + "</strong></p>"
                    + "<p>Vui lòng đăng nhập và tiến hành đổi mật khẩu trong phần <b>Hồ sơ cá nhân</b> để bảo đảm an toàn.</p>"
                    + "</div>";
            emailService.sendMail(email, "Đăng ký thành công qua Google - Thông tin tài khoản", emailContent);

            log.info("Đăng ký mới thành công qua Google cho: {}", email);
        }

        return new CustomOAuth2User(oAuth2User, user);
    }
}