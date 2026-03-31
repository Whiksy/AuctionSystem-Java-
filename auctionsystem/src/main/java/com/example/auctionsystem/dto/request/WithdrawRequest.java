package com.example.auctionsystem.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class WithdrawRequest {
    @NotNull(message = "Số tiền không được để trống")
    @DecimalMin(value = "10000", message = "Số tiền rút tối thiểu là 10.000 ₫")
    private BigDecimal amount;

    @NotBlank(message = "Số điện thoại Momo không được để trống")
    private String momoPhoneNumber;
}