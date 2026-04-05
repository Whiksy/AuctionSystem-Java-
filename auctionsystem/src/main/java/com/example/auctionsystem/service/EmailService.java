package com.example.auctionsystem.service;

import com.example.auctionsystem.utils.EmailTemplateUtil;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);
    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Async
    public void sendMail(String to, String subject, String htmlContent) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, "utf-8");
            helper.setFrom("\"Hệ thống Đấu Giá\" <" + fromEmail + ">");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);
            mailSender.send(mimeMessage);
            logger.info("Đã gửi email thành công tới {}", to);
        } catch (MessagingException e) {
            logger.error("Lỗi khi gửi email tới {}: {}", to, e.getMessage());
        }
    }

    @Async
    public void sendAuctionWinEmail(String buyerEmail, String buyerName, String productName, BigDecimal amount, Integer auctionId, String address) {
        String subject = "🎉 Hóa đơn thanh toán & Xác nhận giao hàng - Phiên đấu giá #" + auctionId;
        String pickupCode = "AP-" + String.format("%06d", auctionId);
        String html = "<div style=\"font-family: Arial, sans-serif; padding: 20px; line-height: 1.6; max-width: 600px; border: 1px solid #ddd; border-radius: 8px;\">"
                + "<h2 style=\"color: #28a745; text-align: center;\">Thanh Toán Thành Công!</h2>"
                + "<p>Xin chào <strong>" + buyerName + "</strong>,</p>"
                + "<p>Hệ thống xác nhận bạn đã thanh toán thành công và chiến thắng phiên đấu giá.</p>"
                + "<table style=\"width: 100%; border-collapse: collapse; margin-top: 15px;\">"
                + "<tr style=\"background-color: #f8f9fa;\"><td style=\"padding: 10px; border: 1px solid #ddd;\"><strong>Sản phẩm:</strong></td><td style=\"padding: 10px; border: 1px solid #ddd;\">" + productName + "</td></tr>"
                + "<tr><td style=\"padding: 10px; border: 1px solid #ddd;\"><strong>Mã đấu giá:</strong></td><td style=\"padding: 10px; border: 1px solid #ddd;\">#" + auctionId + "</td></tr>"
                + "<tr style=\"background-color: #f8f9fa;\"><td style=\"padding: 10px; border: 1px solid #ddd;\"><strong>Tổng thanh toán:</strong></td><td style=\"padding: 10px; border: 1px solid #ddd; color: #d9534f; font-weight: bold;\">" + amount + " ₫</td></tr>"
                + "</table>"
                + "<h3 style=\"margin-top: 25px; color: #dc3545;\">🔐 Mã Xác Nhận Giao Hàng:</h3>"
                + "<p style=\"padding: 15px; background: #fff3cd; border-left: 4px solid #ffc107; font-size: 24px; text-align: center; font-weight: bold; letter-spacing: 3px; color: #d9534f;\">" + pickupCode + "</p>"
                + "<p style=\"color: #dc3545; font-style: italic; font-size: 14px;\">* <strong>QUAN TRỌNG:</strong> CHỈ cung cấp mã này cho người bán <strong>SAU KHI</strong> bạn đã nhận và kiểm tra sản phẩm thành công. Giao mã này đồng nghĩa với việc bạn xác nhận đơn hàng đã hoàn tất.</p>"
                + "<h3 style=\"margin-top: 25px; color: #17a2b8;\">📦 Thông tin giao hàng:</h3>"
                + "<p>Sản phẩm của bạn đang được người bán chuẩn bị và sẽ được giao đến địa chỉ sau:</p>"
                + "<p style=\"padding: 15px; background: #e9ecef; border-left: 4px solid #17a2b8; font-weight: bold;\">" + (address != null && !address.trim().isEmpty() ? address : "Chưa có địa chỉ. Vui lòng liên hệ người bán gấp!") + "</p>"
                + "<p style=\"margin-top: 20px; font-size: 13px; color: #6c757d; text-align: center;\">Cảm ơn bạn đã tin tưởng sử dụng dịch vụ của AuctionSystem.</p>"
                + "</div>";
        sendMail(buyerEmail, subject, html);
    }

    // Bỏ @Async ở đây để tránh lỗi Nested Async (chỉ giữ @Async ở hàm sendMail gốc)
    public void sendOtpEmail(String toEmail, String userName, String otp, String subject) {
        String html = "<div style=\"font-family: Arial, sans-serif; padding: 20px; line-height: 1.6;\">"
                + "<h2>Xin chào " + userName + ",</h2>"
                + "<p>Bạn đã yêu cầu: <b>" + subject + "</b>.</p>"
                + "<p>Mã OTP của bạn là: <strong style=\"font-size: 28px; color: #d9534f; letter-spacing: 3px;\">" + otp + "</strong></p>"
                + "<p>Mã này sẽ hết hạn trong vòng 5 phút.</p>"
                + "<p>Nếu bạn không thực hiện yêu cầu này, vui lòng đổi mật khẩu ngay để bảo mật tài khoản.</p>"
                + "</div>";
        sendMail(toEmail, subject, html);
    }

    @Async
    public void sendPasswordResetEmail(String userEmail, String userName, String resetLink) {
        String subject = "Yêu cầu đặt lại mật khẩu cho tài khoản AuctionPro";
        String html = EmailTemplateUtil.getPasswordResetEmailTemplate(userName, resetLink);
        sendMail(userEmail, subject, html);
    }
}
