package com.example.auctionsystem.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "Promotions")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Promotion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    
    @Column(unique = true, nullable = false)
    private String code;
    
    @Column(name = "reward_amount", nullable = false)
    private BigDecimal rewardAmount;
    
    @Column(name = "max_uses")
    private Integer maxUses;
    
    @Column(name = "used_count")
    private Integer usedCount;
    
    @Column(name = "expiry_date", nullable = false)
    private LocalDateTime expiryDate;
    
    @Column(name = "is_active")
    private boolean isActive = true;
}