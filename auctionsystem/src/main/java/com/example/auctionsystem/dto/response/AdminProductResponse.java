package com.example.auctionsystem.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminProductResponse {
    private Integer id;
    private String name;
    private BigDecimal priceStarting;
    private Integer stock;
    private String sellerName;
    private Boolean isActive;
    private Boolean hasActiveAuction;
}