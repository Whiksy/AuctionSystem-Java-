package com.example.auctionsystem.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception: Những Lỗi Validation (Dữ liệu không hợp lệ)
 * 
 * Chức năng: Ném khi dữ liệu đầu vào không hợp lệ
 * - Email không đúng định dạng
 * - Mật khẩu quá yếu
 * - Trường bắt buộc bị thiếu
 * 
 * HTTP Status: 400 Bad Request
 * 
 * @author System
 * @since 1.0
 */
public class ValidationException extends BaseException {
    
    private static final long serialVersionUID = 1L;
    
    public ValidationException(String message, String entityType) {
        super(
            message,
            HttpStatus.BAD_REQUEST.value(),
            "VALIDATION_ERROR",
            entityType
        );
    }
    
    public ValidationException(String message, String entityType, Throwable cause) {
        super(
            message,
            cause,
            HttpStatus.BAD_REQUEST.value(),
            "VALIDATION_ERROR",
            entityType
        );
    }
}
