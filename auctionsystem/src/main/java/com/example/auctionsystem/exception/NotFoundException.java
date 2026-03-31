package com.example.auctionsystem.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception: Không Tìm Thấy Đối Tượng
 * 
 * Chức năng: Ném khi không tìm thấy entity trong CSDL
 * - Không tìm thấy người dùng
 * - Không tìm thấy sản phẩm
 * - Không tìm thấy đấu giá
 * 
 * HTTP Status: 404 Not Found
 * 
 * @author System
 * @since 1.0
 */
public class NotFoundException extends BaseException {
    
    private static final long serialVersionUID = 1L;
    
    public NotFoundException(String message, String entityType) {
        super(
            message,
            HttpStatus.NOT_FOUND.value(),
            "NOT_FOUND",
            entityType
        );
    }
    
    public NotFoundException(String message, String entityType, Throwable cause) {
        super(
            message,
            cause,
            HttpStatus.NOT_FOUND.value(),
            "NOT_FOUND",
            entityType
        );
    }
}
