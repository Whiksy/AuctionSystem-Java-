package com.example.auctionsystem.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Đơn vị Entity: Thanh Toán
 * 
 * Chức năng: Lưu trữ thông tin giao dịch thanh toán
 * - Loại giao dịch: DEPOSIT (nạp tiền), PAYMENT (thanh toán), WITHDRAWAL (rút tiền), REFUND (hoàn tiền)
 * - Trạng thái: PENDING, SUCCESS, FAILED, CANCELLED
 * - Tích hợp MoMo Payment Gateway
 * - Lưu trữ thông tin giao dịch
 * 
 * @author System
 * @since 1.0
 */
@Entity
@Table(name = "payments", indexes = {
    @Index(name = "idx_payment_user", columnList = "user_id"),
    @Index(name = "idx_payment_status", columnList = "status"),
    @Index(name = "idx_payment_created", columnList = "created_at"),
    @Index(name = "idx_payment_transaction", columnList = "transaction_id", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payment {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "auction_id", foreignKey = @ForeignKey(name = "fk_payment_auction"))
    private Auction auction;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_payment_user"))
    private User user;
    
    @Column(name = "amount", precision = 15, scale = 2)
    private BigDecimal amount;
    
    @Column(name = "type", nullable = false, length = 50)
    @Enumerated(EnumType.STRING)
    private PaymentType type;
    
    @Column(name = "transaction_id", unique = true, length = 255)
    private String transactionId;
    
    @Column(name = "status", nullable = false, length = 50)
    @Enumerated(EnumType.STRING)
    private PaymentStatus status;
    
    @Column(name = "momo_order_id", length = 255)
    private String momoOrderId;
    
    @Column(name = "momo_request_id", length = 255)
    private String momoRequestId;
    
    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @Column(name = "paid_at")
    private LocalDateTime paidAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (status == null) {
            status = PaymentStatus.PENDING;
        }
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    /**
     * Enum định nghĩa các loại giao dịch
     */
    public enum PaymentType {
        DEPOSIT,     // Nạp tiền
        PAYMENT,     // Thanh toán đấu giá
        WITHDRAWAL,  // Rút tiền
        REFUND       // Hoàn tiền
    }
    
    /**
     * Enum định nghĩa các trạng thái thanh toán
     */
    public enum PaymentStatus {
        PENDING,    // Chờ xử lý
        SUCCESS,    // Thành công
        FAILED,     // Thất bại
        CANCELLED   // Hủy
    }
}
