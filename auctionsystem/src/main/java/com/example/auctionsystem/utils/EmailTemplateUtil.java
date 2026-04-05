package com.example.auctionsystem.utils;

import java.math.BigDecimal;

public class EmailTemplateUtil {

    public static String getAuctionWinEmailTemplate(String buyerName, String productName, BigDecimal amount, Integer auctionId) {
        String pickupCode = String.format("AP-%06d", auctionId);
        String qrCodeUrl = "https://api.qrserver.com/v1/create-qr-code/?size=150x150&data=" + pickupCode;
        return String.format(
                "<h1>Chúc mừng %s!</h1>" +
                "<p>Bạn đã thắng phiên đấu giá cho sản phẩm <strong>%s</strong> với mức giá cuối cùng là <strong>%s ₫</strong>.</p>" +
                "<p>Hệ thống đã tự động thanh toán từ ví của bạn.</p>" +
                "<p><strong>Mã nhận hàng của bạn:</strong> <code>%s</code></p>" +
                "<p>Vui lòng xuất trình mã QR bên dưới khi nhận hàng:</p>" +
                "<img src=\"%s\" alt=\"QR Code %s\" style=\"width:150px;height:150px;\" />" +
                "<p>Vui lòng kiểm tra trong mục 'Đấu giá đã thắng' để xem chi tiết.</p>" +
                "<p>Cảm ơn bạn đã tham gia!</p>",
                buyerName, productName, amount.toPlainString(),
                pickupCode, qrCodeUrl, pickupCode);
    }

    public static String getPasswordResetEmailTemplate(String userName, String resetLink) {
        return String.format(
                "<h1>Yêu cầu đặt lại mật khẩu</h1>" +
                "<p>Chào %s,</p>" +
                "<p>Chúng tôi nhận được yêu cầu đặt lại mật khẩu cho tài khoản của bạn. Vui lòng nhấp vào liên kết bên dưới để tạo mật khẩu mới:</p>" +
                "<a href=\"%s\">Đặt lại mật khẩu</a>" +
                "<p>Nếu bạn không yêu cầu điều này, vui lòng bỏ qua email này.</p>",
                userName, resetLink);
    }
}