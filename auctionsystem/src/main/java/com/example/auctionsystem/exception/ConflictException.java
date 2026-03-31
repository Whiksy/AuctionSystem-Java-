package com.example.auctionsystem.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception: Xung Đột Dữ Liệu
 * 
 * Chức năng: Ném khi dữ liệu bị xung đột
 * - Email đã được đăng ký
 * - SKU sản phẩm đã tồn tại
 * - Tài khoản đã được tạo
 * 
 * HTTP Status: 409 Conflict
 * 
 * @author System
 * @since 1.0
 */
public class ConflictException extends BaseException {
    
    private static final long serialVersionUID = 1L;
    
    public ConflictException(String message, String entityType) {
        super(
            message,
            HttpStatus.CONFLICT.value(),
            "CONFLICT",
            entityType
        );
    }
    
    public ConflictException(String message, String entityType, Throwable cause) {
        super(
            message,
            cause,
            HttpStatus.CONFLICT.value(),
            "CONFLICT",
            entityType
        );
    }
}
