package com.example.auctionsystem.repository;

import com.example.auctionsystem.entity.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Repository cho Entity Payment
 */
@Repository
public interface PaymentRepository extends JpaRepository<Payment, Integer> {
    List<Payment> findByUserId(Integer userId);
    List<Payment> findByAuctionId(Integer auctionId);
    Optional<Payment> findByTransactionId(String transactionId);
    Optional<Payment> findByMomoOrderId(String momoOrderId);

    @Query("SELECT SUM(p.amount) FROM Payment p WHERE p.user.id = :userId AND p.type = :type AND p.status = :status")
    Optional<BigDecimal> sumAmountByUserIdAndTypeAndStatus(Integer userId, Payment.PaymentType type, Payment.PaymentStatus status);

    @Query("SELECT SUM(p.amount) FROM Payment p WHERE p.user.id = :userId AND p.type = :type AND p.status = :status AND p.auction IS NULL")
    Optional<BigDecimal> sumAmountByUserIdAndTypeAndStatusAndAuctionIsNull(@Param("userId") Integer userId, @Param("type") Payment.PaymentType type, @Param("status") Payment.PaymentStatus status);

    @Query("SELECT SUM(p.amount) FROM Payment p WHERE p.user.id = :userId AND p.type = :type AND p.status = :status AND p.auction IS NOT NULL")
    Optional<BigDecimal> sumAmountByUserIdAndTypeAndStatusAndAuctionIsNotNull(@Param("userId") Integer userId, @Param("type") Payment.PaymentType type, @Param("status") Payment.PaymentStatus status);

    @Query("SELECT SUM(p.amount) FROM Payment p WHERE p.user.id = :userId AND p.type = :type AND p.status IN :statuses")
    Optional<BigDecimal> sumAmountByUserIdAndTypeAndStatusIn(Integer userId, Payment.PaymentType type, List<Payment.PaymentStatus> statuses);

    @Query("SELECT SUM(p.amount) FROM Payment p WHERE p.auction.seller.id = :sellerId AND p.type = 'PAYMENT' AND p.status = 'SUCCESS'")
    Optional<BigDecimal> sumSalesBySellerId(@Param("sellerId") Integer sellerId);

    List<Payment> findByTypeAndStatus(Payment.PaymentType type, Payment.PaymentStatus status);

    boolean existsByAuctionIdAndUserIdAndStatus(Integer auctionId, Integer userId, Payment.PaymentStatus status);

    void deleteByAuctionIdAndUserIdAndStatus(Integer auctionId, Integer userId, Payment.PaymentStatus status);

    Page<Payment> findByUserIdOrderByCreatedAtDesc(Integer userId, Pageable pageable);
}
