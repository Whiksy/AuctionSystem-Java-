package com.example.auctionsystem.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO: Phản Hồi Thông Tin Ví Tiền
 * 
 * Chức năng: Gửi thông tin số dư ví về frontend
 * 
 * @author System
 * @since 1.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WalletResponse {
    
    private Integer id;
    private Integer userId;
    private BigDecimal balance;
    private BigDecimal totalDeposited;
    private BigDecimal totalWithdrawn;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
