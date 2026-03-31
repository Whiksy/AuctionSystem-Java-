package com.example.auctionsystem.dto.request;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO: Yêu Cầu Tạo Đấu Giá
 * 
 * Chức năng: Nhận dữ liệu từ frontend khi seller tạo phiên đấu giá
 * 
 * @author System
 * @since 1.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateAuctionRequest {
    
    @NotNull(message = "ID sản phẩm không được để trống")
    private Integer productId;
    
    @NotNull(message = "Giá khởi điểm không được để trống")
    @DecimalMin(value = "0.01", message = "Giá phải lớn hơn 0")
    private BigDecimal startingPrice;
    
    private BigDecimal reservePrice;
    
    @NotNull(message = "Ngày bắt đầu không được để trống")
    @Future(message = "Ngày bắt đầu phải trong tương lai")
    private LocalDateTime startDate;
    
    @NotNull(message = "Ngày kết thúc không được để trống")
    private LocalDateTime endDate;
    
    @DecimalMin(value = "1.00", message = "Mức tăng giá tối thiểu phải >= 1.00")
    private BigDecimal minBidIncrement;
    
    private Boolean isAutomatic;
    private BigDecimal autoBidAmount;
}
