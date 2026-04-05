package com.example.auctionsystem.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

/**
 * DTO: Phản Hồi Thông Tin Người Dùng
 * 
 * Chức năng: Gửi thông tin cơ bản của người dùng về frontend
 * 
 * @author System
 * @since 1.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserResponse {
    
    private Integer id;
    private String email;
    private String fullName;
    private String phone;
    private String address;
    private String city;
    private String country;
    private String bio;
    private String avatarUrl;
    private BigDecimal rating;
    private Integer totalAuctionsWon;
    private Integer totalItemsSold;
    private Boolean isVerified;
    private Boolean isActive;
    private Set<String> roles;
    private LocalDateTime createdAt;
    private String googleId;
}
