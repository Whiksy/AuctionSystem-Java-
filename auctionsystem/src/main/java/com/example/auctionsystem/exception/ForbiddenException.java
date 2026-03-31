package com.example.auctionsystem.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception: Cấm Truy Cập (Lỗi Phân Quyền)
 * 
 * Chức năng: Ném khi người dùng không có quyền thực hiện hành động
 * - Người dùng thường cố gắng xóa sản phẩm của người khác
 * - Người dùng không phải admin cố gắng truy cập endpoint admin
 * - Seller cố gắng mua sản phẩm của chính mình
 * 
 * HTTP Status: 403 Forbidden
 * 
 * @author System
 * @since 1.0
 */
public class ForbiddenException extends BaseException {
    
    private static final long serialVersionUID = 1L;
    
    public ForbiddenException(String message, String entityType) {
        super(
            message,
            HttpStatus.FORBIDDEN.value(),
            "FORBIDDEN",
            entityType
        );
    }
    
    public ForbiddenException(String message, String entityType, Throwable cause) {
        super(
            message,
            cause,
            HttpStatus.FORBIDDEN.value(),
            "FORBIDDEN",
            entityType
        );
    }
}
