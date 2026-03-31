package com.example.auctionsystem.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO: Phản Hồi Lỗi Chung Cho Toàn Bộ API
 * 
 * Chức năng: Định dạng chuẩn khi có lỗi
 * 
 * @author System
 * @since 1.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ErrorResponse {
    
    private String error;
    private String message;
    private String entity;
    private Integer status;
    private LocalDateTime timestamp;
    private String path;
}
