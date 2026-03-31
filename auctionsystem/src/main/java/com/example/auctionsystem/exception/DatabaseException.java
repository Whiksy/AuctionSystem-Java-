package com.example.auctionsystem.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception: Lỗi Cơ Sở Dữ Liệu
 * 
 * Chức năng: Ném khi có lỗi truy vấn hoặc kết nối cơ sở dữ liệu
 * - Kết nối database thất bại
 * - Lỗi constraint (unique, foreign key)
 * - Transaction rollback
 * 
 * HTTP Status: 500 Internal Server Error
 * 
 * @author System
 * @since 1.0
 */
public class DatabaseException extends BaseException {
    
    private static final long serialVersionUID = 1L;
    
    public DatabaseException(String message, String entityType) {
        super(
            message,
            HttpStatus.INTERNAL_SERVER_ERROR.value(),
            "DATABASE_ERROR",
            entityType
        );
    }
    
    public DatabaseException(String message, String entityType, Throwable cause) {
        super(
            message,
            cause,
            HttpStatus.INTERNAL_SERVER_ERROR.value(),
            "DATABASE_ERROR",
            entityType
        );
    }
}
