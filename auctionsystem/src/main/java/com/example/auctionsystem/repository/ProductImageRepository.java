package com.example.auctionsystem.repository;

import com.example.auctionsystem.entity.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository cho Entity ProductImage
 */
@Repository
public interface ProductImageRepository extends JpaRepository<ProductImage, Integer> {
    List<ProductImage> findByProductId(Integer productId);
    Optional<ProductImage> findByProductIdAndIsPrimaryTrue(Integer productId);

    void deleteByProductId(Integer productId);
}
