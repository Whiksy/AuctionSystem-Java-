package com.example.auctionsystem.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SoldItemResponse {
    private Integer id;
    private String productName;
    private byte[] image;
    private BigDecimal soldPrice;
    private String buyerName;
    private String buyerEmail;
    private byte[] buyerAvatar;
    private String paymentStatus;
    private boolean isDelivered;
}