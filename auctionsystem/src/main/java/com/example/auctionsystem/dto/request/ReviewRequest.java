package com.example.auctionsystem.dto.request;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO: Yêu Cầu Đánh Giá/Bình Luận
 * 
 * Chức năng: Nhận dữ liệu từ frontend khi người dùng gửi đánh giá
 * 
 * @author System
 * @since 1.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReviewRequest {
    
    @NotNull(message = "ID đấu giá không được để trống")
    private Integer auctionId;
    
    @NotNull(message = "Xếp hạng không được để trống")
    @Min(value = 1, message = "Xếp hạng phải từ 1-5")
    @Max(value = 5, message = "Xếp hạng phải từ 1-5")
    private Integer rating;
    
    @Size(max = 1000, message = "Bình luận tối đa 1000 ký tự")
    private String comment;
    
    private Boolean isPositive;
}
