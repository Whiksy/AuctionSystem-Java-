package com.example.auctionsystem.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WithdrawalRequestResponse {
    private Integer id;
    private BigDecimal amount;
    private String momoPhoneNumber;
    private LocalDateTime createdAt;
    private String userName;
    private String userEmail;
}