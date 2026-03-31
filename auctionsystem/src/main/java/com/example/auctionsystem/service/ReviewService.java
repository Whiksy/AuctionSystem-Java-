package com.example.auctionsystem.service;

import com.example.auctionsystem.dto.request.ReviewRequest;
import com.example.auctionsystem.dto.response.ReviewResponse;
import com.example.auctionsystem.entity.*;
import com.example.auctionsystem.exception.NotFoundException;
import com.example.auctionsystem.exception.ForbiddenException;
import com.example.auctionsystem.exception.ConflictException;
import com.example.auctionsystem.repository.ReviewRepository;
import com.example.auctionsystem.repository.AuctionRepository;
import com.example.auctionsystem.repository.UserRepository;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Dịch Vụ Đánh Giá (Review Service)
 * 
 * Chức năng: Quản lý đánh giá người dùng
 * - Tạo đánh giá mới
 * - Lấy đánh giá của người dùng
 * - Tính toán điểm xếp hạng
 * - Cập nhật xếp hạng người dùng
 * 
 * @author System
 * @since 1.0
 */
@Service
@Slf4j
public class ReviewService {
    
    private final ReviewRepository reviewRepository;
    private final AuctionRepository auctionRepository;
    private final UserRepository userRepository;
    private final AppLogger logger = LoggerFactory.getLogger("ReviewService");
    
    public ReviewService(ReviewRepository reviewRepository,
                        AuctionRepository auctionRepository,
                        UserRepository userRepository) {
        this.reviewRepository = reviewRepository;
        this.auctionRepository = auctionRepository;
        this.userRepository = userRepository;
    }
    
    /**
     * Tạo đánh giá mới
     */
    @Transactional
    public ReviewResponse createReview(ReviewRequest request, Integer reviewerId) {
        logger.info("Tạo đánh giá mới", reviewerId);
        
        // Kiểm tra phiên đấu giá
        Auction auction = auctionRepository.findById(request.getAuctionId())
            .orElseThrow(() -> new NotFoundException("Không tìm thấy phiên đấu giá", "Auction"));
        
        // Kiểm tra phiên đấu giá đã kết thúc
        if (auction.getStatus() != Auction.AuctionStatus.ENDED) {
            throw new ForbiddenException("Chỉ có thể đánh giá phiên đấu giá đã kết thúc", "Review");
        }
        
        // Xác định người được đánh giá (đối phương)
        User reviewee;
        User reviewer = userRepository.findById(reviewerId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy người đánh giá", "User"));
        
        if (auction.getWinner().getId().equals(reviewerId)) {
            // Người thắng cách giá đánh giá seller
            reviewee = auction.getSeller();
        } else if (auction.getSeller().getId().equals(reviewerId)) {
            // Seller đánh giá người thắng cách giá
            reviewee = auction.getWinner();
        } else {
            throw new ForbiddenException("Bạn không phải là bên tham gia phiên đấu giá này", "Review");
        }
        
        // Kiểm tra chưa có đánh giá
        List<Review> existingReview = reviewRepository.findByAuctionId(request.getAuctionId())
            .stream()
            .filter(r -> r.getReviewer().getId().equals(reviewerId))
            .toList();
        
        if (!existingReview.isEmpty()) {
            throw new ConflictException("Bạn đã đánh giá phiên đấu giá này rồi", "Review");
        }
        
        // Tạo đánh giá mới
        Review review = Review.builder()
            .auction(auction)
            .reviewer(reviewer)
            .reviewee(reviewee)
            .rating(request.getRating())
            .comment(request.getComment())
            .isPositive(request.getIsPositive())
            .build();
        
        Review savedReview = reviewRepository.save(review);
        
        // Cập nhật xếp hạng của người được đánh giá
        updateUserRating(reviewee.getId());
        
        logger.info("Tạo đánh giá thành công", savedReview.getId());
        
        return convertToReviewResponse(savedReview);
    }
    
    /**
     * Lấy danh sách đánh giá của một người dùng
     */
    @Transactional(readOnly = true)
    public List<ReviewResponse> getReviewsByUser(Integer userId) {
        return reviewRepository.findByRevieweeId(userId)
            .stream()
            .map(this::convertToReviewResponse)
            .toList();
    }
    
    /**
     * Cập nhật xếp hạng người dùng dựa trên các đánh giá
     */
    @Transactional
    public void updateUserRating(Integer userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));
        
        List<Review> reviews = reviewRepository.findByRevieweeId(userId);
        
        if (reviews.isEmpty()) {
            user.setRating(BigDecimal.ZERO);
        } else {
            BigDecimal totalRating = reviews.stream()
                .map(review -> BigDecimal.valueOf(review.getRating()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            
            BigDecimal averageRating = totalRating.divide(
                BigDecimal.valueOf(reviews.size()),
                2,
                java.math.RoundingMode.HALF_UP
            );
            
            user.setRating(averageRating);
        }
        
        userRepository.save(user);
    }
    
    /**
     * Chuyển Review entity thành ReviewResponse DTO
     */
    private ReviewResponse convertToReviewResponse(Review review) {
        return ReviewResponse.builder()
            .id(review.getId())
            .auctionId(review.getAuction().getId())
            .reviewerId(review.getReviewer().getId())
            .reviewerName(review.getReviewer().getFullName())
            .revieweeId(review.getReviewee().getId())
            .revieweeName(review.getReviewee().getFullName())
            .rating(review.getRating())
            .comment(review.getComment())
            .isPositive(review.getIsPositive())
            .createdAt(review.getCreatedAt())
            .build();
    }
}
