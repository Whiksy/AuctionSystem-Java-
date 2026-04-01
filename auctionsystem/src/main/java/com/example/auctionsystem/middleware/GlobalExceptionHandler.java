package com.example.auctionsystem.middleware;

import com.example.auctionsystem.exception.BaseException;
import com.example.auctionsystem.utils.ErrorMessageTranslator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import org.springframework.web.context.request.ServletWebRequest;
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
    
    /**
     * Xử lý các exception tùy chỉnh (BaseException)
     */
    @ExceptionHandler(BaseException.class)
    public ResponseEntity<Map<String, Object>> handleBaseException(BaseException ex, WebRequest request) {
        log.error("BaseException handled: {} - {}", ex.getErrorCode(), ex.getMessage());
        Map<String, Object> body = buildErrorBody(ex.getErrorCode(), ex.getMessage(), HttpStatus.valueOf(ex.getHttpStatus()), request, null);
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
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
            errors.put(error.getField(), error.getDefaultMessage())
        );

        Map<String, Object> body = buildErrorBody("VALIDATION_ERROR", "Dữ liệu đầu vào không hợp lệ.", HttpStatus.BAD_REQUEST, request, errors);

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
        String message = "Dữ liệu tải lên quá lớn. Vui lòng chọn tệp có kích thước nhỏ hơn.";
        Map<String, Object> body = buildErrorBody("PAYLOAD_TOO_LARGE", message, HttpStatus.PAYLOAD_TOO_LARGE, request, null);
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(body);
    }

    /**
     * Xử lý lỗi không tìm thấy tài nguyên tĩnh (như favicon.ico)
     */
    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ResponseEntity<Void> handleNoResourceFoundException() {
        return ResponseEntity.notFound().build(); // Trả về 404 (chuẩn) thay vì 500
    }

    /**
     * Xử lý các exception khác
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGlobalException(Exception ex, WebRequest request) {
        log.error("Lỗi toàn cục không mong đợi", ex);
        // Thay đổi để hiển thị đích danh lỗi thay vì thông báo chung chung
        Map<String, Object> body = buildErrorBody("INTERNAL_SERVER_ERROR", "Lỗi Backend: " + ex.getMessage() + " (" + ex.getClass().getSimpleName() + ")", HttpStatus.INTERNAL_SERVER_ERROR, request, null);
        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(body);
    }

    private Map<String, Object> buildErrorBody(String errorCode, String message, HttpStatus status, WebRequest request, Map<String, String> validationErrors) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", status.value());
        body.put("error", errorCode);
        body.put("message", ErrorMessageTranslator.translate(message));

        if (request != null) {
            body.put("path", request.getDescription(false).replace("uri=", ""));
            if (request instanceof ServletWebRequest) {
                body.put("method", ((ServletWebRequest) request).getHttpMethod().name());
            }
        }
        if (validationErrors != null && !validationErrors.isEmpty()) {
            body.put("errors", validationErrors);
        }
        return body;
    }
}
