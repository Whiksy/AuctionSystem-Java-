package com.example.auctionsystem.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO: Phản Hồi Thông Tin Sản Phẩm
 * 
 * Chức năng: Gửi thông tin sản phẩm về frontend
 * 
 * @author System
 * @since 1.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductResponse {
    
    private Integer id;
    private String name;
    private String description;
    private Integer categoryId;
    private String categoryName;
    private BigDecimal priceStarting;
    private String condition;
    private String brand;
    private String sku;
    private Integer stock;
    private Boolean isActive;
    private Integer sellerId;
    private String sellerName;
    private BigDecimal sellerRating;
    private LocalDateTime createdAt;
    private Boolean isInActiveAuction; // Thêm cờ nhận biết sản phẩm đang đấu giá
    private List<ProductImageResponse> images;
}
