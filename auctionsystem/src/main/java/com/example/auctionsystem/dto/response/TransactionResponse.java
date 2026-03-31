package com.example.auctionsystem.dto.response;

import com.example.auctionsystem.entity.Payment;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TransactionResponse {
    private Integer id;
    private String transactionId;
    private BigDecimal amount;
    private Payment.PaymentStatus status;
    private LocalDateTime createdAt;
    private Payment.PaymentType type;
}