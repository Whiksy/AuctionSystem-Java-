package com.example.auctionsystem.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ConfirmOtpRequest {

    @NotBlank(message = "Mã OTP không được để trống")
    private String otp;
}