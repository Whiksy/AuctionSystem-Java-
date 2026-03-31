package com.example.auctionsystem.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * Đơn vị Entity: Tin Nhắn Chat
 * 
 * Chức năng: Lưu trữ tin nhắn giữa người dùng
 * - Ghi lại người gửi (sender) và người nhận (receiver)
 * - Theo dõi trạng thái đã đọc
 * - Hỗ trợ hệ thống chat giữa người bán và người mua
 * 
 * @author System
 * @since 1.0
 */
@Entity
@Table(name = "messages", indexes = {
    @Index(name = "idx_message_receiver", columnList = "receiver_id"),
    @Index(name = "idx_message_read", columnList = "is_read"),
    @Index(name = "idx_message_created", columnList = "created_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Message {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sender_id", nullable = false, foreignKey = @ForeignKey(name = "fk_message_sender"))
    private User sender;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "receiver_id", nullable = false, foreignKey = @ForeignKey(name = "fk_message_receiver"))
    private User receiver;
    
    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;
    
    @Column(name = "is_read")
    private Boolean isRead;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        isRead = isRead != null ? isRead : false;
    }
}
