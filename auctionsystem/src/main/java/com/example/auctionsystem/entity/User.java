package com.example.auctionsystem.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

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
    @Index(name = "idx_user_created", columnList = "created_at"),
    @Index(name = "idx_user_phone", columnList = "phone", unique = true)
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
    
    @Column(name = "full_name", nullable = false, length = 255)
    private String fullName;
    
    @Column(name = "avatar", columnDefinition = "LONGBLOB")
    private byte[] avatar;
    
    @Column(name = "phone", unique = true, length = 20)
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
    
    @Column(name = "otp_code", length = 10)
    private String otpCode;

    @Column(name = "otp_expiry")
    private LocalDateTime otpExpiry;

    @Column(name = "pending_email", length = 255)
    private String pendingEmail;
    
    @Column(name = "pending_phone", length = 20)
    private String pendingPhone;
    
    @Column(name = "google_id", unique = true, length = 255)
    private String googleId;
    
    @Column(name = "facebook_id", unique = true, length = 255)
    private String facebookId;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @Builder.Default
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.EAGER, orphanRemoval = true)
    private Set<UserRole> userRoles = new HashSet<>();

    @Transient
    public Set<Role> getRoles() {
        if (userRoles == null) return new HashSet<>();
        return userRoles.stream().map(UserRole::getRole).collect(Collectors.toSet());
    }

    public void addRole(Role role) {
        if (this.userRoles == null) {
            this.userRoles = new HashSet<>();
        }
        if (this.userRoles.stream().noneMatch(ur -> ur.getRole().getName().equals(role.getName()))) {
            UserRole userRole = UserRole.builder().user(this).role(role).build();
            this.userRoles.add(userRole);
        }
    }

    public void setRoles(java.util.Set<Role> roles) {
        if (this.userRoles != null) {
            this.userRoles.clear();
        } else {
            this.userRoles = new java.util.HashSet<>();
        }
        if (roles != null) {
            roles.forEach(role -> this.userRoles.add(UserRole.builder().user(this).role(role).build()));
        }
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (isActive == null) isActive = true;
        if (isVerified == null) isVerified = false;
        if (rating == null) rating = BigDecimal.valueOf(5.00);
        if (totalAuctionsWon == null) totalAuctionsWon = 0;
        if (totalItemsSold == null) totalItemsSold = 0;
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
