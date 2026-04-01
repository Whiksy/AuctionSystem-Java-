package com.example.auctionsystem.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Đơn vị Entity: Người Dùng
 * 
 * Chức năng: Lưu trữ thông tin cá nhân của người dùng trong hệ thống
 * - Thông tin cơ bản: email, mật khẩu, họ tên
 * - Thông tin liên hệ: điện thoại, địa chỉ
 * - Xác thực: xác minh email, OAuth (Google, Facebook)
 * - Xếp hạng và thống kê bán hàng
 * 
 * @author System
 * @since 1.0
 */
@Entity
@Table(name = "users", indexes = {
    @Index(name = "idx_user_email", columnList = "email", unique = true),
    @Index(name = "idx_user_active", columnList = "is_active"),
    @Index(name = "idx_user_created", columnList = "created_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;
    
    @Column(name = "email", unique = true, nullable = false, length = 255)
    private String email;
    
    @Column(name = "password_hash", length = 255)
    private String passwordHash;
    
    @Column(name = "full_name", length = 255)
    private String fullName;
    
    @Column(name = "avatar", columnDefinition = "LONGBLOB")
    private byte[] avatar;
    
    @Column(name = "phone", length = 20)
    private String phone;
    
    @Column(name = "address", length = 500)
    private String address;
    
    @Column(name = "city", length = 100)
    private String city;
    
    @Column(name = "postal_code", length = 20)
    private String postalCode;
    
    @Column(name = "country", length = 100)
    private String country;
    
    @Column(name = "bio", columnDefinition = "TEXT")
    private String bio;
    
    @Column(name = "rating", precision = 3, scale = 2)
    private BigDecimal rating;
    
    @Column(name = "total_auctions_won")
    private Integer totalAuctionsWon;
    
    @Column(name = "total_items_sold")
    private Integer totalItemsSold;
    
    @Column(name = "is_verified")
    private Boolean isVerified;
    
    @Column(name = "is_active")
    private Boolean isActive;
    
    @Column(name = "google_id", unique = true, length = 255)
    private String googleId;
    
    @Column(name = "facebook_id", unique = true, length = 255)
    private String facebookId;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "user_roles",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<Role> roles = new HashSet<>();
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        isActive = true;
        isVerified = false;
        rating = BigDecimal.valueOf(5.00);
        totalAuctionsWon = 0;
        totalItemsSold = 0;
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
