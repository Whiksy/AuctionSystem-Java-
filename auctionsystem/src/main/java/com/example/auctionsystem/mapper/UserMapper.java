package com.example.auctionsystem.mapper;

import com.example.auctionsystem.dto.response.UserResponse;
import com.example.auctionsystem.entity.Role;
import com.example.auctionsystem.entity.User;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@Component
public class UserMapper {

    public UserResponse toUserResponse(User user) {
        if (user == null) {
            return null;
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
                .avatar(user.getAvatar())
                .rating(user.getRating())
                .totalAuctionsWon(user.getTotalAuctionsWon())
                .totalItemsSold(user.getTotalItemsSold())
                .isVerified(user.getIsVerified())
                .isActive(user.getIsActive())
                .roles(user.getRoles().stream()
                        .map(Role::getName)
                        .collect(Collectors.toSet()))
                .createdAt(user.getCreatedAt())
                .build();
    }
}