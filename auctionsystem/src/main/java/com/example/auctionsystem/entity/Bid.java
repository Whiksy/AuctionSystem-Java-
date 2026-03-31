package com.example.auctionsystem.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Đơn vị Entity: Lượt Đấu Giá
 * 
 * Chức năng: Lưu trữ lịch sử nấu giá của người dùng
 * - Theo dõi mỗi lượt nấu giá
 * - Ghi lại số tiền, thời gian, địa chỉ IP
 * - Hỗ trợ nấu giá thủ công và tự động
 * 
 * @author System
 * @since 1.0
 */
@Entity
@Table(name = "bids", indexes = {
    @Index(name = "idx_bid_auction", columnList = "auction_id"),
    @Index(name = "idx_bid_bidder", columnList = "bidder_id"),
    @Index(name = "idx_bid_time", columnList = "bid_time")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Bid {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "auction_id", nullable = false, foreignKey = @ForeignKey(name = "fk_bid_auction"))
    private Auction auction;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bidder_id", nullable = false, foreignKey = @ForeignKey(name = "fk_bid_bidder"))
    private User bidder;
    
    @Column(name = "amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;
    
    @Column(name = "is_automatic")
    private Boolean isAutomatic;
    
    @Column(name = "bid_time", nullable = false, updatable = false)
    private LocalDateTime bidTime;
    
    @Column(name = "ip_address", length = 45)
    private String ipAddress;
    
    @PrePersist
    protected void onCreate() {
        bidTime = LocalDateTime.now();
        isAutomatic = isAutomatic != null ? isAutomatic : false;
    }
}
