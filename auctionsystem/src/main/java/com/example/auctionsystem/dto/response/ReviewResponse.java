package com.example.auctionsystem.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO: Phản Hồi Thông Tin Bình Luận/Đánh Giá
 * 
 * Chức năng: Gửi thông tin đánh giá về frontend
 * 
 * @author System
 * @since 1.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReviewResponse {
    
    private Integer id;
    private Integer auctionId;
    private Integer reviewerId;
    private String reviewerName;
    private Integer revieweeId;
    private String revieweeName;
    private Integer rating;
    private String comment;
    private Boolean isPositive;
    private LocalDateTime createdAt;
}
