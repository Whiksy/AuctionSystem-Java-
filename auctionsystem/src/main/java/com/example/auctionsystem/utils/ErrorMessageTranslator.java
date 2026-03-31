package com.example.auctionsystem.utils;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ErrorMessageTranslator {

    private static final Map<String, String> dictionary = new ConcurrentHashMap<>();
    private static final Pattern BID_PATTERN = Pattern.compile("Bid must be at least (\\d+(\\.\\d+)?) \\(current bid is (\\d+(\\.\\d+)?)\\)");
    private static final Pattern REQUIRED_PATTERN = Pattern.compile("(.+) is required");


    static {
        dictionary.put("Invalid email or password", "Email hoặc mật khẩu không chính xác.");
        dictionary.put("Email already registered", "Email này đã được đăng ký trong hệ thống.");
        dictionary.put("No token provided", "Vui lòng đăng nhập để thực hiện chức năng này.");
        dictionary.put("Invalid or expired token", "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại.");
        dictionary.put("User not authenticated", "Bạn chưa đăng nhập.");
        dictionary.put("Current password is incorrect", "Mật khẩu hiện tại không chính xác.");
        dictionary.put("New password must be different from current password", "Mật khẩu mới không được trùng với mật khẩu cũ.");
        dictionary.put("Auction is not active", "Phiên đấu giá này hiện không hoạt động.");
        dictionary.put("Auction has ended", "Phiên đấu giá này đã kết thúc.");
        dictionary.put("You are already the highest bidder. Other bidders must outbid you.", "Bạn hiện đang là người trả giá cao nhất. Hãy đợi người khác ra giá.");
        dictionary.put("Cannot cancel auction with existing bids", "Không thể hủy phiên đấu giá khi đã có người đặt giá.");
        dictionary.put("Can only refund successful payments", "Chỉ có thể hoàn tiền cho những giao dịch đã thành công.");
        dictionary.put("A product can have a maximum of 5 images", "Một sản phẩm chỉ được tải lên tối đa 5 ảnh. Vui lòng chọn lại.");
    }

    public static String translate(String message) {
        if (message == null || message.isEmpty()) {
            return "Lỗi không xác định";
        }

        // Ưu tiên dịch chính xác
        String translated = dictionary.get(message);
        if (translated != null) {
            return translated;
        }

        // Xử lý các câu lỗi động
        Matcher bidMatcher = BID_PATTERN.matcher(message);
        if (bidMatcher.find()) {
            return String.format("Giá đặt thầu phải từ %s (giá hiện tại đang là %s)", bidMatcher.group(1), bidMatcher.group(3));
        }
        
        Matcher requiredMatcher = REQUIRED_PATTERN.matcher(message);
        if (requiredMatcher.find()) {
            return String.format("%s là thông tin bắt buộc", requiredMatcher.group(1));
        }

        // Trả về thông báo gốc nếu không có trong từ điển
        return message;
    }
}
