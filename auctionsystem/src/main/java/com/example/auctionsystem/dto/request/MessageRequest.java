package com.example.auctionsystem.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO: Yêu Cầu Gửi Tin Nhắn
 * 
 * Chức năng: Nhận dữ liệu từ frontend khi người dùng gửi tin nhắn
 * 
 * @author System
 * @since 1.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MessageRequest {
    
    @NotNull(message = "ID người nhận không được để trống")
    private Integer receiverId;
    
    @NotBlank(message = "Nội dung tin nhắn không được để trống")
    @Size(min = 1, max = 5000, message = "Nội dung tin nhắn phải từ 1-5000 ký tự")
    private String content;
}
