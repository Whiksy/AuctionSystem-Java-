package com.example.auctionsystem.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * Đơn vị Entity: Bình Luận & Xếp Hạng
 * 
 * Chức năng: Lưu trữ đánh giá và bình luận của người dùng
 * - Xếp hạng: 1-5 sao
 * - Người viết bình luận (reviewer) đánh giá người bị đánh giá (reviewee)
 * - Bình luận tích cực/tiêu cực
 * - Liên kết với phiên đấu giá
 * 
 * @author System
 * @since 1.0
 */
@Entity
@Table(name = "reviews", indexes = {
    @Index(name = "idx_review_reviewee", columnList = "reviewee_id"),
    @Index(name = "idx_review_rating", columnList = "rating"),
    @Index(name = "idx_review_created", columnList = "created_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Review {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "auction_id", nullable = false, foreignKey = @ForeignKey(name = "fk_review_auction"))
    private Auction auction;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewer_id", nullable = false, foreignKey = @ForeignKey(name = "fk_review_reviewer"))
    private User reviewer;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewee_id", nullable = false, foreignKey = @ForeignKey(name = "fk_review_reviewee"))
    private User reviewee;
    
    @Column(name = "rating")
    private Integer rating;
    
    @Column(name = "comment", columnDefinition = "TEXT")
    private String comment;
    
    @Column(name = "is_positive")
    private Boolean isPositive;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
