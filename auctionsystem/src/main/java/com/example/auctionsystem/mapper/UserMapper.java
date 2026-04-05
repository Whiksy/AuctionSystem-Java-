package com.example.auctionsystem.mapper;

import com.example.auctionsystem.dto.response.UserResponse;
import com.example.auctionsystem.entity.Role;
import com.example.auctionsystem.entity.User;
import org.springframework.stereotype.Component;

import java.util.Base64;
import java.util.stream.Collectors;

@Component
public class UserMapper {

    public UserResponse toUserResponse(User user) {
        if (user == null) {
            return null;
        }

        String avatarUrl = null;
        if (user.getAvatar() != null && user.getAvatar().length > 0) {
            String avatarStr = new String(user.getAvatar());
            
            // Dọn dẹp chuỗi đề phòng dữ liệu trong DB bị dính ký tự xuống dòng, khoảng trắng hoặc ngoặc kép
            avatarStr = avatarStr.replaceAll("[\\r\\n\\t]", "").trim();
            if (avatarStr.startsWith("\"") && avatarStr.endsWith("\"")) {
                avatarStr = avatarStr.substring(1, avatarStr.length() - 1);
            }

            // Kiểm tra xem dữ liệu lưu trong DB đã có sẵn prefix "data:image..." do frontend gửi chưa
            if (avatarStr.startsWith("data:image")) {
                avatarUrl = avatarStr;
            } else {
                // Nếu là dạng nhị phân thuần túy, tiến hành mã hóa
                String base64Avatar = Base64.getEncoder().encodeToString(user.getAvatar());
                avatarUrl = "data:image/jpeg;base64," + base64Avatar;
            }
        }

        return UserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .phone(user.getPhone())
                .address(user.getAddress())
                .city(user.getCity())
                .country(user.getCountry())
                .bio(user.getBio())
                .avatarUrl(avatarUrl)
                .rating(user.getRating())
                .totalAuctionsWon(user.getTotalAuctionsWon())
                .totalItemsSold(user.getTotalItemsSold())
                .isVerified(user.getIsVerified())
                .isActive(user.getIsActive())
                .googleId(user.getGoogleId())
                .roles(user.getRoles().stream()
                        .map(Role::getName)
                        .collect(Collectors.toSet()))
                .createdAt(user.getCreatedAt())
                .build();
    }
}