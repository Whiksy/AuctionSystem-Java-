package com.example.auctionsystem.middleware;

import com.example.auctionsystem.exception.BaseException;
import com.example.auctionsystem.utils.ErrorMessageTranslator;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Xử Lý Exception Toàn Cục
 * 
 * Chức năng: Bắt và xử lý tất cả exceptions trong ứng dụng
 * - Chuyển exceptions thành HTTP response
 * - Định dạng error response chuẩn
 * - Logging error
 * 
 * Error Response Format:
 * {
 *   "error": "ERROR_CODE",
 *   "message": "Mô tả lỗi",
 *   "timestamp": "2026-03-31T12:00:00",
 *   "status": 400
 * }
 * 
 * @author System
 * @since 1.0
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {
    
    private final ObjectMapper objectMapper;
    
    public GlobalExceptionHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }
    
    /**
     * Xử lý các exception tùy chỉnh (BaseException)
     */
    @ExceptionHandler(BaseException.class)
    public ResponseEntity<Map<String, Object>> handleBaseException(BaseException ex, WebRequest request) {
        log.error("BaseException: {}", ex.getMessage(), ex);
        
        Map<String, Object> body = new HashMap<>();
        body.put("error", ex.getErrorCode());
        body.put("message", ErrorMessageTranslator.translate(ex.getMessage()));
        body.put("entity", ex.getEntityType());
        body.put("timestamp", LocalDateTime.now());
        body.put("status", ex.getHttpStatus());
        body.put("path", request.getDescription(false).replace("uri=", ""));
        
        return ResponseEntity
            .status(ex.getHttpStatus())
            .body(body);
    }
    
    /**
     * Xử lý validation errors (@Valid)
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationException(
        MethodArgumentNotValidException ex, WebRequest request) {
        
        log.error("Validation Error: {}", ex.getMessage());
        
        Map<String, Object> body = new HashMap<>();
        Map<String, String> errors = new HashMap<>();
        
        ex.getBindingResult().getFieldErrors().forEach(error ->
            errors.put(error.getField(), error.getDefaultMessage())
        );
        
        body.put("error", "VALIDATION_ERROR");
        body.put("message", "Dữ liệu đầu vào không hợp lệ. Vui lòng kiểm tra lại các trường thông tin.");
        body.put("errors", errors);
        body.put("timestamp", LocalDateTime.now());
        body.put("status", HttpStatus.BAD_REQUEST.value());
        body.put("path", request.getDescription(false).replace("uri=", ""));
        
        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(body);
    }
    
    /**
     * Xử lý lỗi dung lượng file quá lớn (PayloadTooLargeError bên Node.js)
     */
    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> handleMaxSizeException(org.springframework.web.multipart.MaxUploadSizeExceededException ex, WebRequest request) {
        log.error("Lỗi vượt quá dung lượng: {}", ex.getMessage());
        
        Map<String, Object> body = new HashMap<>();
        body.put("error", "PAYLOAD_TOO_LARGE");
        body.put("message", "Dữ liệu tải lên quá lớn (ví dụ: hình ảnh có độ phân giải quá cao). Vui lòng giảm kích thước.");
        body.put("timestamp", LocalDateTime.now());
        body.put("status", HttpStatus.PAYLOAD_TOO_LARGE.value());
        body.put("path", request.getDescription(false).replace("uri=", ""));
        
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(body);
    }

    /**
     * Xử lý các exception khác
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGlobalException(Exception ex, WebRequest request) {
        log.error("Lỗi toàn cục không mong đợi", ex);
        
        Map<String, Object> body = new HashMap<>();
        body.put("error", "INTERNAL_SERVER_ERROR");
        body.put("message", "Lỗi máy chủ nội bộ. Vui lòng thử lại sau.");
        body.put("timestamp", LocalDateTime.now());
        body.put("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
        body.put("path", request.getDescription(false).replace("uri=", ""));
        
        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(body);
    }
}
