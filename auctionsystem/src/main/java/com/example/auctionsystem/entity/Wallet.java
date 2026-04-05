package com.example.auctionsystem.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Đơn vị Entity: Ví Tiền
 * 
 * Chức năng: Quản lý số dư ví điện tử của người dùng
 * - Lưu trữ số dư tài khoản
 * - Theo dõi tổng nạp/rút
 * - Ghi lại lần cập nhật cuối cùng
 * - Hỗ trợ các giao dịch: nạp tiền, thanh toán, rút tiền
 * 
 * @author System
 * @since 1.0
 */
@Entity
@Table(name = "wallets", indexes = {
    @Index(name = "idx_wallet_user", columnList = "user_id", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Wallet {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;
    
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true, foreignKey = @ForeignKey(name = "fk_wallet_user"))
    private User user;
    
    @Column(name = "balance", nullable = false, precision = 15, scale = 2)
    private BigDecimal balance;
    
    @Column(name = "total_deposited", precision = 15, scale = 2)
    private BigDecimal totalDeposited;
    
    @Column(name = "total_withdrawn", precision = 15, scale = 2)
    private BigDecimal totalWithdrawn;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (balance == null) balance = BigDecimal.ZERO;
        if (totalDeposited == null) totalDeposited = BigDecimal.ZERO;
        if (totalWithdrawn == null) totalWithdrawn = BigDecimal.ZERO;
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
