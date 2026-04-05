package com.example.auctionsystem.service;

import com.example.auctionsystem.entity.User;
import com.example.auctionsystem.exception.ValidationException;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
public class OtpService {

    private final EmailService emailService;
    private final AppLogger logger = LoggerFactory.getLogger("OtpService");
    private static final SecureRandom random = new SecureRandom();

    public enum OtpAction {
        REGISTRATION("Xác thực tài khoản AuctionSystem"),
        CHANGE_PHONE("Xác nhận thay đổi số điện thoại"),
        CHANGE_EMAIL("Xác nhận thay đổi địa chỉ email"),
        CHANGE_PASSWORD("Xác nhận thay đổi mật khẩu");

        private final String subject;
        OtpAction(String subject) { this.subject = subject; }
        public String getSubject() { return subject; }
    }

    public OtpService(EmailService emailService) {
        this.emailService = emailService;
    }

    public void generateAndSendOtp(User user, OtpAction action, String targetEmail) {
        String otp = String.format("%06d", random.nextInt(999999));
        user.setOtpCode(otp);
        user.setOtpExpiry(LocalDateTime.now().plusMinutes(5)); // OTP có hiệu lực 5 phút

        String emailToSend = (targetEmail != null && !targetEmail.isBlank()) ? targetEmail : user.getEmail();

        emailService.sendOtpEmail(emailToSend, user.getFullName(), otp, action.getSubject());
        logger.info("Đã gửi mã OTP cho {} với hành động {}", emailToSend, action.name());
    }

    public void generateAndSendOtp(User user, OtpAction action) {
        generateAndSendOtp(user, action, null);
    }

    public void verifyOtp(User user, String providedOtp) {
        if (user.getOtpCode() == null || user.getOtpExpiry() == null) {
            throw new ValidationException("Không có mã OTP nào đang chờ xác thực.", "OTP");
        }
        if (user.getOtpExpiry().isBefore(LocalDateTime.now())) {
            throw new ValidationException("Mã OTP đã hết hạn. Vui lòng thử lại.", "OTP");
        }
        if (!user.getOtpCode().equals(providedOtp)) {
            throw new ValidationException("Mã OTP không chính xác.", "OTP");
        }
    }

    public void clearOtp(User user) {
        user.setOtpCode(null);
        user.setOtpExpiry(null);
    }
}
