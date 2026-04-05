package com.example.auctionsystem.dto.request;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class PromotionRequest {
    private String code;
    private BigDecimal rewardAmount;
    private Integer maxUses;
    private LocalDateTime expiryDate;
}