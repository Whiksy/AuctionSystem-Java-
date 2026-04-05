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
    private String imageUrl; // URL hoặc Data URI của ảnh sản phẩm
    private BigDecimal winningPrice;
    private String buyerName;
    private String buyerEmail;
    private String buyerPhone;
    private String buyerAddress;
    private String buyerAvatarUrl; // URL hoặc Data URI của avatar người mua
    private String paymentStatus;
    private boolean isDelivered;
}