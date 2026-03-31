package com.example.auctionsystem.repository;

import com.example.auctionsystem.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository cho Entity Review
 */
@Repository
public interface ReviewRepository extends JpaRepository<Review, Integer> {
    List<Review> findByRevieweeId(Integer revieweeId);
    List<Review> findByAuctionId(Integer auctionId);
}
