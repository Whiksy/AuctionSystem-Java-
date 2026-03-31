package com.example.auctionsystem.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * Đơn vị Entity: Hình Ảnh Sản Phẩm
 * 
 * Chức năng: Lưu trữ hình ảnh của sản phẩm
 * - Hỗ trợ nhiều hình ảnh cho một sản phẩm
 * - Đánh dấu hình ảnh chính (thumbnail)
 * - Lưu trữ dạng Base64 hoặc Binary
 * - Theo dõi thứ tự hiển thị
 * 
 * @author System
 * @since 1.0
 */
@Entity
@Table(name = "product_images", indexes = {
    @Index(name = "idx_product_image_product", columnList = "product_id"),
    @Index(name = "idx_product_image_primary", columnList = "is_primary")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductImage {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false, foreignKey = @ForeignKey(name = "fk_product_image_product"))
    private Product product;
    
    @Column(name = "image", columnDefinition = "LONGBLOB")
    private byte[] image;
    
    @Column(name = "image_mime_type", length = 50)
    private String imageMimeType;
    
    @Column(name = "is_primary")
    private Boolean isPrimary;
    
    @Column(name = "display_order")
    private Integer displayOrder;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        isPrimary = isPrimary != null ? isPrimary : false;
        imageMimeType = imageMimeType != null ? imageMimeType : "image/jpeg";
        displayOrder = displayOrder != null ? displayOrder : 0;
    }
}
