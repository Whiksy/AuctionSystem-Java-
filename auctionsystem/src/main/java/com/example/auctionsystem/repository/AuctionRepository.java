package com.example.auctionsystem.repository;

import com.example.auctionsystem.entity.Auction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository cho Entity Auction
 * 
 * Chức năng: Truy cập dữ liệu Auction từ cơ sở dữ liệu
 * - Tìm đấu giá theo trạng thái
 * - Tìm đấu giá theo người bán
 * - Tìm đấu giá sắp kết thúc
 * 
 * @author System
 * @since 1.0
 */
@Repository
public interface AuctionRepository extends JpaRepository<Auction, Integer>, JpaSpecificationExecutor<Auction> {
    
    /**
     * Tìm đấu giá đang hoạt động
     */
    List<Auction> findByStatus(Auction.AuctionStatus status);
    
    /**
     * Tìm đấu giá của một seller
     */
    List<Auction> findBySellerId(Integer sellerId);
    
    /**
     * Tìm đấu giá của một sản phẩm
     */
    List<Auction> findByProductId(Integer productId);
    
    /**
     * Tìm đấu giá có thời gian kết thúc trong khoảng
     */
    List<Auction> findByEndDateBetween(LocalDateTime startDate, LocalDateTime endDate);
    
    /**
     * Tìm đấu giá sắp kết thúc
     */
    List<Auction> findByStatusAndEndDateBefore(Auction.AuctionStatus status, LocalDateTime now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Auction a WHERE a.id = :id")
    Optional<Auction> findByIdWithLock(@Param("id") Integer id);

    long countByStatus(Auction.AuctionStatus status);

    long countBySellerIdAndStatus(Integer sellerId, Auction.AuctionStatus status);

    long countBySellerIdAndStatusIn(Integer sellerId, List<Auction.AuctionStatus> statuses);

    org.springframework.data.domain.Page<Auction> findBySellerIdAndProductNameContaining(Integer sellerId, String productName, org.springframework.data.domain.Pageable pageable);

    @Query("SELECT a FROM Auction a WHERE a.seller.id = :sellerId AND a.status IN ('ENDED', 'PROCESSING') AND a.winner IS NOT NULL AND (:searchTerm IS NULL OR a.product.name LIKE %:searchTerm%)")
    org.springframework.data.domain.Page<Auction> findSoldItemsBySeller(@Param("sellerId") Integer sellerId, @Param("searchTerm") String searchTerm, org.springframework.data.domain.Pageable pageable);

    @Query("SELECT DISTINCT b.auction FROM Bid b WHERE b.bidder.id = :userId AND b.auction.status = :status")
    Page<Auction> findAuctionsUserIsBiddingOn(@Param("userId") Integer userId, @Param("status") Auction.AuctionStatus status, Pageable pageable);

    @Query("SELECT a FROM Auction a WHERE a.winner.id = :winnerId ORDER BY a.endDate DESC")
    Page<Auction> findWonAuctionsByUserId(@Param("winnerId") Integer winnerId, Pageable pageable);

    List<Auction> findByStatusAndCreatedAtBefore(Auction.AuctionStatus status, LocalDateTime date);
}
