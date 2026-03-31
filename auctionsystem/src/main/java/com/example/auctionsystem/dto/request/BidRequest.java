package com.example.auctionsystem.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * DTO: Yêu Cầu Đấu Giá
 * 
 * Chức năng: Nhận dữ liệu từ frontend khi người dùng thực hiện nấu giá
 * 
 * @author System
 * @since 1.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BidRequest {
    
    @NotNull(message = "ID đấu giá không được để trống")
    private Integer auctionId;
    
    @NotNull(message = "Số tiền không được để trống")
    @DecimalMin(value = "0.01", message = "Số tiền phải lớn hơn 0")
    private BigDecimal amount;
    
    private Boolean isAutomatic;
}
