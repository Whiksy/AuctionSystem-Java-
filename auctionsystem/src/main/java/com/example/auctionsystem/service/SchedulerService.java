package com.example.auctionsystem.service;

import com.example.auctionsystem.entity.Auction;
import com.example.auctionsystem.repository.AuctionRepository;
import com.example.auctionsystem.repository.PasswordResetTokenRepository;
import com.example.auctionsystem.repository.ProductRepository;
import com.example.auctionsystem.logger.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Dịch Vụ Lập Lịch (Scheduler Service)
 * 
 * Chức năng: Xử lý các tác vụ theo lịch
 * - Kết thúc phiên đấu giá hết hạn
 * - Xử lý thanh toán tự động
 * - Gửi thông báo đến người dùng
 * - Làm sạch dữ liệu cũ
 * 
 * @author System
 * @since 1.0
 */
@Service
@EnableScheduling
public class SchedulerService {
    
    private final AuctionRepository auctionRepository;
    private final ProductRepository productRepository;
    private final WalletService walletService;
    private final EmailService emailService;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final LoggerFactory.AppLogger logger = LoggerFactory.getLogger("SchedulerService");

    public SchedulerService(AuctionRepository auctionRepository,
                            ProductRepository productRepository,
                            WalletService walletService,
                            EmailService emailService,
                            PasswordResetTokenRepository passwordResetTokenRepository,
                            SimpMessagingTemplate messagingTemplate) {
        this.auctionRepository = auctionRepository;
        this.productRepository = productRepository;
        this.walletService = walletService;
        this.emailService = emailService;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.messagingTemplate = messagingTemplate;
    }
    
    /**
     * Kết thúc phiên đấu giá hết hạn
     * Chạy mỗi phút
     */
    @Scheduled(fixedRate = 60000) // 60 giây
    @Transactional
    public void endExpiredAuctions() {
        logger.info("Bắt đầu kiểm tra phiên đấu giá hết hạn");
        
        LocalDateTime now = LocalDateTime.now();
        
        // Tìm tất cả phiên đấu giá đang hoạt động và đã hết thời gian
        List<Auction> expiredAuctions = auctionRepository.findByStatusAndEndDateBefore(
            Auction.AuctionStatus.ACTIVE,
            now
        );
        
        for (Auction auction : expiredAuctions) {
            // Nếu có người đặt giá cao nhất, họ sẽ là người thắng cuộc
            if (auction.getHighestBidder() != null) {
                auction.setWinner(auction.getHighestBidder());
                logger.info("Đấu giá {} có người thắng cuộc: User {}", auction.getId(), auction.getWinner().getId());

                // Cố gắng thanh toán tự động
                boolean paymentSuccess = walletService.payForWonAuction(auction.getId());
                if (paymentSuccess) {
                    auction.setStatus(Auction.AuctionStatus.PROCESSING); // Chuyển sang trạng thái chờ giao hàng
                    emailService.sendAuctionWinEmail(
                            auction.getWinner().getEmail(), 
                            auction.getWinner().getFullName(), 
                            auction.getProduct().getName(), 
                            auction.getCurrentPrice(), 
                            auction.getId(),
                            auction.getWinner().getAddress() // Bổ sung địa chỉ ship hàng
                    );
                messagingTemplate.convertAndSend("/queue/notifications-" + auction.getWinner().getId(), Map.of("type", "AUCTION_WON", "message", "Chúc mừng! Bạn đã thắng đấu giá: " + auction.getProduct().getName()));
                } else {
                    auction.setStatus(Auction.AuctionStatus.ENDED); // Thanh toán thất bại, giữ trạng thái ENDED
                messagingTemplate.convertAndSend("/queue/notifications-" + auction.getWinner().getId(), Map.of("type", "PAYMENT_STATUS", "message", "Bạn đã thắng đấu giá nhưng ví không đủ tiền. Vui lòng nạp thêm tiền!", "isError", true));
                }
            } else {
                // Không có ai đặt giá, chỉ cần kết thúc
                auction.setStatus(Auction.AuctionStatus.ENDED);
            }
            auction.setEndedAt(now);
            auctionRepository.save(auction);
            logger.info("Kết thúc phiên đấu giá", auction.getId());

            // Gửi thông báo WebSocket
            Map<String, Object> payload = new HashMap<>();
            payload.put("id", auction.getId());
            payload.put("status", auction.getStatus().toString());
            payload.put("winnerName", auction.getWinner() != null ? auction.getWinner().getFullName() : null);
            logger.info("Gửi WebSocket AUCTION_ENDED/PROCESSING: {}", payload);
            messagingTemplate.convertAndSend("/topic/auctions", payload);
        }
        
        logger.info("Kết thúc kiểm tra phiên đấu giá", expiredAuctions.size() + " phiên");
    }
    
    /**
     * Làm sạch dữ liệu cũ
     * Chạy mỗi ngày lúc 3 giờ sáng
     */
    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void cleanupOldData() {
        logger.info("Bắt đầu làm sạch dữ liệu cũ");

        LocalDateTime now = LocalDateTime.now();

        // Xóa các token reset mật khẩu đã hết hạn
        passwordResetTokenRepository.deleteByExpiryDateBefore(now);

        // Xóa các phiên đấu giá đã hủy quá 30 ngày
        List<Auction> oldCancelledAuctions = auctionRepository.findByStatusAndCreatedAtBefore(
                Auction.AuctionStatus.CANCELLED, now.minusDays(30));
        if (!oldCancelledAuctions.isEmpty()) {
            auctionRepository.deleteAll(oldCancelledAuctions);
            logger.info("Đã xóa {} phiên đấu giá đã hủy quá 30 ngày", oldCancelledAuctions.size());
        }

        // Xóa các sản phẩm không hoạt động quá 30 ngày (không có phiên đấu giá active)
        productRepository.findByIsActiveFalseAndUpdatedAtBefore(now.minusDays(30)).stream()
                .filter(p -> p.getAuctions() == null || p.getAuctions().stream()
                        .noneMatch(a -> a.getStatus() == Auction.AuctionStatus.ACTIVE))
                .forEach(p -> {
                    productRepository.delete(p);
                    logger.info("Đã xóa sản phẩm không hoạt động {} ({})", p.getId(), p.getName());
                });

        logger.info("Làm sạch dữ liệu cũ hoàn tất");
    }
}
