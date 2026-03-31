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
    public void sendAuctionWinEmail(String buyerEmail, String buyerName, String productName, BigDecimal amount, Integer auctionId) {
        String subject = "🎉 Chúc mừng! Bạn đã thắng phiên đấu giá";
        String html = EmailTemplateUtil.getAuctionWinEmailTemplate(buyerName, productName, amount, auctionId);
        sendMail(buyerEmail, subject, html);
    }

    @Async
    public void sendPasswordResetEmail(String userEmail, String userName, String resetLink) {
        String subject = "Yêu cầu đặt lại mật khẩu cho tài khoản AuctionPro";
        String html = EmailTemplateUtil.getPasswordResetEmailTemplate(userName, resetLink);
        sendMail(userEmail, subject, html);
    }
}
