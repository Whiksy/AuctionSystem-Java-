package com.example.auctionsystem.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Đơn vị Entity: Sản Phẩm
 * 
 * Chức năng: Lưu trữ thông tin sản phẩm được đăng lên hệ thống
 * - Thông tin cơ bản: tên, mô tả, danh mục
 * - Giá khởi điểm, số lượng kho
 * - Thông tin sản phẩm: thương hiệu, tình trạng, SKU
 * - Liên kết với người bán (seller_id)
 * 
 * @author System
 * @since 1.0
 */
@Entity
@Table(name = "products", indexes = {
    @Index(name = "idx_product_seller", columnList = "seller_id"),
    @Index(name = "idx_product_category", columnList = "category_id"),
    @Index(name = "idx_product_active", columnList = "is_active")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Product {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seller_id", nullable = false, foreignKey = @ForeignKey(name = "fk_product_seller"))
    private User seller;
    
    @Column(name = "name", nullable = false, length = 255)
    private String name;
    
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", foreignKey = @ForeignKey(name = "fk_product_category"))
    private Category category;
    
    @Column(name = "price_starting", nullable = false, precision = 15, scale = 2)
    private BigDecimal priceStarting;
    
    @Column(name = "`condition`", length = 50)
    private String condition;
    
    @Column(name = "brand", length = 100)
    private String brand;
    
    @Column(name = "sku", unique = true, length = 100)
    private String sku;
    
    @Column(name = "stock")
    private Integer stock;
    
    @Column(name = "is_active")
    private Boolean isActive;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Auction> auctions;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductImage> images;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (isActive == null) isActive = true;
        if (stock == null) stock = 1;
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
