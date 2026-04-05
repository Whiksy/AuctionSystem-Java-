package com.example.auctionsystem.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO: Phản Hồi Thông Tin Lượt Đấu Giá
 * 
 * Chức năng: Gửi thông tin lịch sử nấu giá về frontend
 * 
 * @author System
 * @since 1.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BidResponse {
    
    private Integer id;
    private Integer auctionId;
    private Integer bidderId;
    private String bidderName;
    private String productName;
    private BigDecimal amount;
    private Boolean isAutomatic;
    private LocalDateTime bidTime;
    private String ipAddress;
    private String auctionStatus; // BỔ SUNG: Trạng thái của phiên đấu giá
}
