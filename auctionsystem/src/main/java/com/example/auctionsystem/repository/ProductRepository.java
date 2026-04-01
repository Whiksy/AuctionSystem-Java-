package com.example.auctionsystem.repository;

import com.example.auctionsystem.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository cho Entity Product
 * 
 * Chức năng: Truy cập dữ liệu Product từ cơ sở dữ liệu
 * - Tìm sản phẩm theo category
 * - Tìm sản phẩm theo seller
 * - CRUD operations
 * 
 * @author System
 * @since 1.0
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, Integer>, JpaSpecificationExecutor<Product> {
    
    /**
     * Tìm các sản phẩm theo category
     */
    List<Product> findByCategoryId(Integer categoryId);
    
    /**
     * Tìm các sản phẩm theo seller
     */
    List<Product> findBySellerId(Integer sellerId);
    
    /**
     * Tìm sản phẩm theo SKU
     */
    Optional<Product> findBySku(String sku);
    
    /**
     * Tìm sản phẩm đang hoạt động
     */
    List<Product> findByIsActiveTrue();

    Page<Product> findBySellerIdAndNameContaining(Integer sellerId, String name, Pageable pageable);

    long countBySellerId(Integer sellerId);

    List<Product> findBySellerIdAndStockGreaterThanAndIsActiveTrue(Integer sellerId, int stock);

    Optional<Product> findByAuctionsId(Integer auctionId);

    Page<Product> findAllByOrderByCreatedAtDesc(Pageable pageable);

    List<Product> findByIsActiveFalseAndUpdatedAtBefore(LocalDateTime date);
}
