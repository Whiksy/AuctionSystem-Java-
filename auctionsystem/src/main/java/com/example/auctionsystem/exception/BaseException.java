package com.example.auctionsystem.exception;

/**
 * Exception Cơ Sở - Cha của tất cả exceptions tùy chỉnh
 * 
 * Chức năng: Cung cấp lớp cha cho tất cả exceptions trong hệ thống
 * - Ghi lại mã lỗi (error code)
 * - Ghi lại đối tượng bị ảnh hưởng (entity type)
 * 
 * @author System
 * @since 1.0
 */
public abstract class BaseException extends RuntimeException {
    
    private static final long serialVersionUID = 1L;
    
    private final String errorCode;
    private final String entityType;
    private final int httpStatus;
    
    public BaseException(String message, int httpStatus, String errorCode, String entityType) {
        super(message);
        this.httpStatus = httpStatus;
        this.errorCode = errorCode;
        this.entityType = entityType;
    }
    
    public BaseException(String message, Throwable cause, int httpStatus, String errorCode, String entityType) {
        super(message, cause);
        this.httpStatus = httpStatus;
        this.errorCode = errorCode;
        this.entityType = entityType;
    }
    
    public String getErrorCode() {
        return errorCode;
    }
    
    public String getEntityType() {
        return entityType;
    }
    
    public int getHttpStatus() {
        return httpStatus;
    }
}
