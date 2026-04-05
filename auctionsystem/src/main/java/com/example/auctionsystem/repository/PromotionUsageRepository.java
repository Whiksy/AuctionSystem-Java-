package com.example.auctionsystem.repository;
import com.example.auctionsystem.entity.PromotionUsage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PromotionUsageRepository extends JpaRepository<PromotionUsage, Integer> {
    boolean existsByPromotionIdAndUserId(Integer promotionId, Integer userId);
}