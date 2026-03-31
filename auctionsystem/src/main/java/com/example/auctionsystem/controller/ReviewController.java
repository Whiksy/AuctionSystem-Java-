package com.example.auctionsystem.controller;

import com.example.auctionsystem.dto.request.ReviewRequest;
import com.example.auctionsystem.dto.response.ReviewResponse;
import com.example.auctionsystem.service.ReviewService;
import com.example.auctionsystem.security.SecurityUtils;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

/**
 * API Điều Khiển Đánh Giá (Review Controller)
 * 
 * Điểm cuối (Endpoints):
 * - POST /api/reviews - Tạo đánh giá
 * - GET /api/reviews/user/{userId} - Lấy đánh giá của người dùng
 * 
 * @author System
 * @since 1.0
 */
@RestController
@RequestMapping("/api/reviews")
@Slf4j
public class ReviewController {
    
    private final ReviewService reviewService;
    private final SecurityUtils securityUtils;
    private final AppLogger logger = LoggerFactory.getLogger("ReviewController");
    
    public ReviewController(ReviewService reviewService, SecurityUtils securityUtils) {
        this.reviewService = reviewService;
        this.securityUtils = securityUtils;
    }
    
    /**
     * Tạo đánh giá
     * POST /api/reviews
     */
    @PostMapping
    public ResponseEntity<ReviewResponse> createReview(@Valid @RequestBody ReviewRequest request) {
        Integer reviewerId = securityUtils.getCurrentUserId();
        
        logger.info("Tạo đánh giá mới");
        ReviewResponse review = reviewService.createReview(request, reviewerId);
        return ResponseEntity.status(HttpStatus.CREATED).body(review);
    }
    
    /**
     * Lấy danh sách đánh giá của người dùng
     * GET /api/reviews/user/{userId}
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<ReviewResponse>> getReviewsByUser(@PathVariable Integer userId) {
        logger.info("Lấy đánh giá của người dùng", userId);
        List<ReviewResponse> reviews = reviewService.getReviewsByUser(userId);
        return ResponseEntity.ok(reviews);
    }
}
