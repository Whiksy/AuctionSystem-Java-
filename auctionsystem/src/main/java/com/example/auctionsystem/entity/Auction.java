package com.example.auctionsystem.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Đơn vị Entity: Đấu Giá
 * 
 * Chức năng: Lưu trữ thông tin phiên đấu giá
 * - Trạng thái: ACTIVE, ENDED, CANCELLED, PROCESSING
 * - Theo dõi giá hiện tại, người nấu giá cao nhất
 * - Thời gian bắt đầu và kết thúc
 * - Hỗ trợ đấu giá tự động (auto bidding)
 * 
 * @author System
 * @since 1.0
 */
@Entity
@Table(name = "auctions", indexes = {
    @Index(name = "idx_auction_product", columnList = "product_id"),
    @Index(name = "idx_auction_seller", columnList = "seller_id"),
    @Index(name = "idx_auction_status", columnList = "status"),
    @Index(name = "idx_auction_end_date", columnList = "end_date"),
    @Index(name = "idx_auction_created", columnList = "created_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Auction {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false, foreignKey = @ForeignKey(name = "fk_auction_product"))
    private Product product;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seller_id", nullable = false, foreignKey = @ForeignKey(name = "fk_auction_seller"))
    private User seller;
    
    @Column(name = "starting_price", nullable = false, precision = 15, scale = 2)
    private BigDecimal startingPrice;
    
    @Column(name = "current_price", nullable = false, precision = 15, scale = 2)
    private BigDecimal currentPrice;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "highest_bidder_id", foreignKey = @ForeignKey(name = "fk_auction_highest_bidder"))
    private User highestBidder;
    
    @Column(name = "reserve_price", precision = 15, scale = 2)
    private BigDecimal reservePrice;
    
    @Column(name = "start_date", nullable = false)
    private LocalDateTime startDate;
    
    @Column(name = "end_date", nullable = false)
    private LocalDateTime endDate;
    
    @Column(name = "status", nullable = false, length = 50)
    @Enumerated(EnumType.STRING)
    private AuctionStatus status;
    
    @Column(name = "total_bids")
    private Integer totalBids;
    
    @Column(name = "min_bid_increment", precision = 10, scale = 2)
    private BigDecimal minBidIncrement;
    
    @Column(name = "is_automatic")
    private Boolean isAutomatic;
    
    @Column(name = "auto_bid_amount", precision = 15, scale = 2)
    private BigDecimal autoBidAmount;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "winner_id", foreignKey = @ForeignKey(name = "fk_auction_winner"))
    private User winner;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @Column(name = "ended_at")
    private LocalDateTime endedAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (status == null) status = AuctionStatus.ACTIVE;
        if (totalBids == null) totalBids = 0;
        if (isAutomatic == null) isAutomatic = false;
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    /**
     * Enum định nghĩa các trạng thái đấu giá
     */
    public enum AuctionStatus {
        ACTIVE,      // Đang hoạt động
        ENDED,       // Kết thúc bình thường
        CANCELLED,   // Hủy
        PROCESSING   // Đang xử lý (chuẩn bị kết thúc)
    }
}
