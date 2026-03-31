package com.example.auctionsystem.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception: Không Được Phép (Lỗi Xác Thực)
 * 
 * Chức năng: Ném khi người dùng không xác thực
 * - Token JWT không hợp lệ
 * - Token JWT hết hạn
 * - Không cung cấp token
 * - Thông tin đăng nhập sai
 * 
 * HTTP Status: 401 Unauthorized
 * 
 * @author System
 * @since 1.0
 */
public class UnauthorizedException extends BaseException {
    
    private static final long serialVersionUID = 1L;
    
    public UnauthorizedException(String message, String entityType) {
        super(
            message,
            HttpStatus.UNAUTHORIZED.value(),
            "UNAUTHORIZED",
            entityType
        );
    }
    
    public UnauthorizedException(String message, String entityType, Throwable cause) {
        super(
            message,
            cause,
            HttpStatus.UNAUTHORIZED.value(),
            "UNAUTHORIZED",
            entityType
        );
    }
}
