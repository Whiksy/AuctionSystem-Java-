package com.example.auctionsystem.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO: Phản Hồi Thông Tin Đấu Giá
 * 
 * Chức năng: Gửi thông tin phiên đấu giá về frontend
 * 
 * @author System
 * @since 1.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuctionResponse {
    
    private Integer id;
    private Integer productId;
    private String productName;
    private String productDescription;
    private Integer sellerId;
    private String sellerName;
    private BigDecimal startingPrice;
    private BigDecimal currentPrice;
    private Integer highestBidderId;
    private String highestBidderName;
    private BigDecimal reservePrice;
    private BigDecimal minBidIncrement;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private String status;
    private Integer totalBids;
    private Integer winnerId;
    private String winnerName;
    private Long remainingTimeInSeconds;
    private Boolean isOngoing;
    private LocalDateTime createdAt;
    private List<String> imageUrls;
    private String paymentStatus;
}
