package com.example.auctionsystem.repository;

import com.example.auctionsystem.entity.Bid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository cho Entity Bid
 */
@Repository
public interface BidRepository extends JpaRepository<Bid, Integer> {
    Page<Bid> findByAuctionIdOrderByBidTimeDesc(Integer auctionId, Pageable pageable);
    List<Bid> findByAuctionIdOrderByBidTimeDesc(Integer auctionId);
    Page<Bid> findByBidderIdOrderByBidTimeDesc(Integer bidderId, Pageable pageable);
    Integer countByAuctionId(Integer auctionId);

    Optional<Bid> findTopByAuctionIdAndBidderIdNotAndIsAutomaticTrueOrderByAmountDesc(Integer auctionId, Integer bidderId);

    List<Bid> findByAuctionIdAndBidderIdAndIsAutomaticTrue(Integer auctionId, Integer bidderId);
}
