package com.example.auctionsystem.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserResponse {
    private Integer id;
    private String fullName;
    private String email;
    private byte[] avatar;
    private Boolean isActive;
    private String roles;
}