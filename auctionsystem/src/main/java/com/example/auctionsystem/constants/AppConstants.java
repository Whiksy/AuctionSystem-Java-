package com.example.auctionsystem.constants;

import java.math.BigDecimal;

/**
 * Hằng Số Ứng Dụng (Application Constants)
 * 
 * Chức năng: Lưu trữ các hằng số được sử dụng trên toàn hệ thống
 * 
 * @author System
 * @since 1.0
 */
public class AppConstants {
    
    /**
     * Default Values (Giá Trị Mặc Định)
     */
    public static final String DEFAULT_TIMEZONE = "Asia/Ho_Chi_Minh";
    public static final String DEFAULT_LOCALE = "vi_VN";
    public static final String DEFAULT_DATE_FORMAT = "yyyy-MM-dd";
    public static final String DEFAULT_DATETIME_FORMAT = "yyyy-MM-dd HH:mm:ss";
    public static final String DEFAULT_TIME_FORMAT = "HH:mm:ss";
    
    /**
     * JWT Settings (Cấu Hình JWT)
     */
    public static final long JWT_EXPIRATION_TIME = 86400000L; // 24 hours
    public static final String JWT_TOKEN_PREFIX = "Bearer ";
    public static final String JWT_HEADER_STRING = "Authorization";
    
    /**
     * Role Constants (Hằng Số Vai Trò)
     */
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_SELLER = "SELLER";
    public static final String ROLE_BUYER = "BUYER";
    public static final String ROLE_USER = "USER";
    
    /**
     * Pagination (Phân Trang)
     */
    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final int MAX_PAGE_SIZE = 100;
    
    /**
     * File Upload (Tải Lên Tệp)
     */
    public static final long MAX_FILE_SIZE = 5242880L; // 5MB
    public static final String[] ALLOWED_FILE_TYPES = { "image/jpeg", "image/png", "image/gif", "image/webp" };
    
    /**
     * Currency & Payment (Tiền Tệ & Thanh Toán)
     */
    public static final String DEFAULT_CURRENCY = "VND";
    public static final BigDecimal MINIMUM_DEPOSIT = new BigDecimal("10000");
    public static final BigDecimal MINIMUM_BID_INCREMENT = new BigDecimal("1000");
    
    /**
     * Auction Settings (Cấu Hình Đấu Giá)
     */
    public static final int DEFAULT_AUCTION_DURATION_HOURS = 7;
    public static final int MIN_AUCTION_DURATION_MINUTES = 5;
    public static final int MAX_AUCTION_DURATION_DAYS = 30;
    
    /**
     * Validation Rules (Quy Tắc Xác Thực)
     */
    public static final int MIN_PASSWORD_LENGTH = 6;
    public static final int MAX_PASSWORD_LENGTH = 50;
    public static final int MIN_USERNAME_LENGTH = 2;
    public static final int MAX_USERNAME_LENGTH = 50;
    public static final int MAX_DESCRIPTION_LENGTH = 5000;
    
    /**
     * Cache Settings (Cấu Hình Cache)
     */
    public static final long CACHE_EXPIRATION_TIME = 3600000L; // 1 hour
    public static final String CACHE_PREFIX = "auction_";
    
    /**
     * Email Settings (Cấu Hình Email)
     */
    public static final String EMAIL_FROM = "noreply@auctionsystem.com";
    public static final String EMAIL_SUBJECT_WELCOME = "Chào mừng bạn đến với AuctionSystem";
    public static final String EMAIL_SUBJECT_AUCTION_END = "Phiên đấu giá kết thúc";
    public static final String EMAIL_SUBJECT_PAYMENT = "Xác nhận thanh toán";
    
    /**
     * Error Messages (Thông Báo Lỗi)
     */
    public static final String ERROR_INVALID_TOKEN = "Token không hợp lệ";
    public static final String ERROR_EMAIL_EXISTS = "Email đã được sử dụng";
    public static final String ERROR_USER_NOT_FOUND = "Không tìm thấy người dùng";
    public static final String ERROR_INSUFFICIENT_BALANCE = "Số dư không đủ";
    public static final String ERROR_AUCTION_ENDED = "Phiên đấu giá đã kết thúc";
    
    /**
     * Success Messages (Thông Báo Thành Công)
     */
    public static final String SUCCESS_REGISTER = "Đăng ký thành công";
    public static final String SUCCESS_LOGIN = "Đăng nhập thành công";
    public static final String SUCCESS_DEPOSIT = "Nạp tiền thành công";
    public static final String SUCCESS_BID = "Nấu giá thành công";
    
    /**
     * WebSocket Endpoints (Điểm Cuối WebSocket)
     */
    public static final String WS_ENDPOINT = "/ws/auction";
    public static final String WS_TOPIC_BIDS = "/topic/bids";
    public static final String WS_TOPIC_AUCTIONS = "/topic/auctions";
    public static final String WS_APP_BID = "/app/bid";
    public static final String WS_APP_AUCTION = "/app/auction";
    
    /**
     * API Endpoints (Điểm Cuối API)
     */
    public static final String API_PREFIX = "/api";
    public static final String API_AUTH = API_PREFIX + "/auth";
    public static final String API_PRODUCTS = API_PREFIX + "/products";
    public static final String API_AUCTIONS = API_PREFIX + "/auctions";
    public static final String API_BIDS = API_PREFIX + "/bids";
    public static final String API_PAYMENTS = API_PREFIX + "/payments";
    public static final String API_USERS = API_PREFIX + "/users";
    public static final String API_REVIEWS = API_PREFIX + "/reviews";
    public static final String API_MESSAGES = API_PREFIX + "/messages";
    public static final String API_ADMIN = API_PREFIX + "/admin";
}
