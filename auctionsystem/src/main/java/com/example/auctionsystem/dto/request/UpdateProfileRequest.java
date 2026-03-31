package com.example.auctionsystem.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateProfileRequest {
    @Size(min = 2, max = 50, message = "Tên phải từ 2-50 ký tự")
    private String fullName;

    private String phone;

    private String address;

    private String city;

    private String country;

    private String bio;
}