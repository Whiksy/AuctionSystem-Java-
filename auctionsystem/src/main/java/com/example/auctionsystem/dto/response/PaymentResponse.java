package com.example.auctionsystem.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO: Phản Hồi Thông Tin Thanh Toán
 * 
 * Chức năng: Gửi thông tin giao dịch thanh toán về frontend
 * 
 * @author System
 * @since 1.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentResponse {
    
    private Integer id;
    private Integer auctionId;
    private Integer userId;
    private BigDecimal amount;
    private String type;
    private String transactionId;
    private String status;
    private String momoOrderId;
    private String errorMessage;
    private LocalDateTime createdAt;
    private LocalDateTime paidAt;
}
