package com.example.auctionsystem.service;

import com.example.auctionsystem.dto.request.BidRequest;
import com.example.auctionsystem.dto.response.BidResponse;
import com.example.auctionsystem.entity.*;
import com.example.auctionsystem.exception.NotFoundException;
import com.example.auctionsystem.exception.ForbiddenException;
import com.example.auctionsystem.exception.ValidationException;
import com.example.auctionsystem.repository.ActivityRepository;
import com.example.auctionsystem.repository.BidRepository;
import com.example.auctionsystem.repository.AuctionRepository;
import com.example.auctionsystem.repository.UserRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Dịch Vụ Đấu Giá (Bidding Service)
 * 
 * Chức năng: Quản lý các lượt nấu giá
 * - Tạo lượt nấu giá mới
 * - Xác thực lượt nấu giá
 * - Thực hiện đấu giá tự động
 * - Lấy lịch sử nấu giá
 * 
 * @author System
 * @since 1.0
 */
@Service
@Slf4j
public class BiddingService {
    
    private final BidRepository bidRepository;
    private final AuctionRepository auctionRepository;
    private final UserRepository userRepository;
    private final ActivityRepository activityRepository;
    private final AppLogger logger = LoggerFactory.getLogger("BiddingService");
    
    public BiddingService(BidRepository bidRepository,
                         AuctionRepository auctionRepository,
                         UserRepository userRepository,
                         ActivityRepository activityRepository) {
        this.bidRepository = bidRepository;
        this.auctionRepository = auctionRepository;
        this.userRepository = userRepository;
        this.activityRepository = activityRepository;
    }
    
    /**
     * Tạo lượt nấu giá mới
     */
    @Transactional
    public BidResponse placeBid(BidRequest request, Integer bidderId, String ipAddress) {
        logger.info("Tạo lượt nấu giá mới", bidderId);

        // Kiểm tra phiên đấu giá
        // SỬ DỤNG PESSIMISTIC LOCK: Khóa hàng dữ liệu của phiên đấu giá này lại.
        // Mọi giao dịch khác cố gắng truy cập vào auction này sẽ phải chờ.
        Auction auction = auctionRepository.findByIdWithLock(request.getAuctionId())
            .orElseThrow(() -> new NotFoundException("Không tìm thấy phiên đấu giá", "Auction"));
        
        // Kiểm tra phiên đấu giá có đang hoạt động
        if (auction.getStatus() != Auction.AuctionStatus.ACTIVE) {
            throw new ForbiddenException("Phiên đấu giá không còn hoạt động", "Auction");
        }
        
        // Kiểm tra thời gian
        LocalDateTime now = LocalDateTime.now();
        if (now.isAfter(auction.getEndDate())) {
            throw new ForbiddenException("Phiên đấu giá đã kết thúc", "Auction");
        }
        
        // Kiểm tra số tiền
        if (request.getAmount().compareTo(auction.getCurrentPrice()) <= 0) {
            throw new ValidationException("Số tiền phải cao hơn giá hiện tại", "Bid");
        }
        
        // Kiểm tra seller không thể nấu giá sản phẩm của chính mình
        if (auction.getSeller().getId().equals(bidderId)) {
            throw new ForbiddenException("Bạn không thể nấu giá sản phẩm của chính mình", "Bid");
        }
        
        // Kiểm tra ví có đủ tiền
        User bidder = userRepository.findById(bidderId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));
        
        // Nếu đây là một proxy bid, vô hiệu hóa các proxy bid cũ của cùng người dùng cho phiên này
        if (request.getIsAutomatic() != null && request.getIsAutomatic()) {
            List<Bid> oldProxyBids = bidRepository.findByAuctionIdAndBidderIdAndIsAutomaticTrue(auction.getId(), bidderId);
            if (!oldProxyBids.isEmpty()) {
                oldProxyBids.forEach(oldBid -> oldBid.setIsAutomatic(false));
                bidRepository.saveAll(oldProxyBids);
                logger.info("Đã vô hiệu hóa " + oldProxyBids.size() + " proxy bid cũ của người dùng " + bidderId + " cho phiên đấu giá " + auction.getId());
            }
        }

        // Tạo bid mới
        Bid bid = Bid.builder()
            .auction(auction)
            .bidder(bidder)
            .amount(request.getAmount())
            .isAutomatic(request.getIsAutomatic() != null ? request.getIsAutomatic() : false)
            .ipAddress(ipAddress)
            .build();
        
        Bid savedBid = bidRepository.save(bid);
        
        // Cập nhật thông tin auction
        auction.setCurrentPrice(request.getAmount());
        auction.setHighestBidder(bidder);
        auction.setTotalBids(auction.getTotalBids() + 1);
        auctionRepository.save(auction);

        // Ghi lại hoạt động
        Activity activity = Activity.builder()
                .user(bidder)
                .action("BID")
                .targetType("AUCTION")
                .targetId(auction.getId())
                .description("User " + bidder.getFullName() + " placed a bid of " + request.getAmount() + " on auction " + auction.getId())
                .build();
        activityRepository.save(activity);
        
        // Sau khi một lượt bid được đặt, kích hoạt cơ chế auto-bidding
        processAutoBiddingForAuction(auction);

        logger.info("Tạo lượt nấu giá thành công", savedBid.getId());
        
        return convertToBidResponse(savedBid);
    }
    
    /**
     * Xử lý các lượt đặt giá tự động sau khi có một lượt đặt giá mới.
     * @param auction Phiên đấu giá vừa có cập nhật.
     */
    @Transactional
    public void processAutoBiddingForAuction(Auction auction) {
        boolean bidWar;
        do {
            bidWar = false;
            // Tìm proxy bid cao nhất từ một người dùng khác (không phải người đang giữ giá cao nhất hiện tại)
            Optional<Bid> opponentProxyBidOpt = bidRepository.findTopByAuctionIdAndBidderIdNotAndIsAutomaticTrueOrderByAmountDesc(
                    auction.getId(), auction.getHighestBidder().getId());

            if (opponentProxyBidOpt.isPresent()) {
                Bid opponentProxyBid = opponentProxyBidOpt.get();
                // Kiểm tra xem giá thầu tối đa của đối thủ có cao hơn giá hiện tại không
                if (opponentProxyBid.getAmount().compareTo(auction.getCurrentPrice()) > 0) {
                    // Tính toán giá đặt tự động mới
                    BigDecimal newBidAmount = auction.getCurrentPrice().add(auction.getMinBidIncrement());
                    // Giá mới không được vượt quá giá thầu tối đa của đối thủ
                    if (newBidAmount.compareTo(opponentProxyBid.getAmount()) > 0) {
                        newBidAmount = opponentProxyBid.getAmount();
                    }
                    
                    // Lượt đặt giá này là kết quả của một proxy bid, không phải là một proxy bid mới.
                    // isAutomatic=true chỉ dành cho lượt đặt giá đầu tiên của người dùng để thiết lập mức giá trần của họ.
                    // isAutomatic=false cho các lượt đặt giá được hệ thống tự động tạo ra sau đó.
                    // Đặt giá tự động cho đối thủ
                    Bid autoBid = Bid.builder()
                        .auction(auction)
                        .bidder(opponentProxyBid.getBidder())
                        .amount(newBidAmount)
                        .isAutomatic(false) // Lượt đặt giá này là kết quả của một proxy bid, không phải là một proxy bid mới
                        .bidTime(LocalDateTime.now())
                        .build();
                    bidRepository.save(autoBid);

                    // Cập nhật lại trạng thái phiên đấu giá
                    auction.setCurrentPrice(newBidAmount);
                    auction.setHighestBidder(opponentProxyBid.getBidder());
                    auction.setTotalBids(auction.getTotalBids() + 1);
                    auctionRepository.save(auction);

                    logger.info("Auto-bid được đặt cho user " + opponentProxyBid.getBidder().getId() + " tại phiên đấu giá " + auction.getId() + " với giá " + newBidAmount);
                    bidWar = true; // Một lượt bid đã được đặt, có thể cần lặp lại để xem có ai khác phản hồi không
                }
            }
        } while (bidWar);
    }
    
    /**
     * Lấy lịch sử nấu giá của một phiên đấu giá
     */
    @Transactional(readOnly = true)
    public Page<BidResponse> getBidsByAuction(Integer auctionId, int page, int limit) {
        Pageable pageable = PageRequest.of(page, limit);
        Page<Bid> bidPage = bidRepository.findByAuctionIdOrderByBidTimeDesc(auctionId, pageable);
        return bidPage.map(this::convertToBidResponse);
    }

    /**
     * Lấy toàn bộ lịch sử đấu giá của một phiên (không phân trang)
     * Dùng cho trang chi tiết của Admin.
     */
    @Transactional(readOnly = true)
    public List<BidResponse> getBidsByAuction(Integer auctionId) {
        List<Bid> bids = bidRepository.findByAuctionIdOrderByBidTimeDesc(auctionId);
        return bids.stream()
                .map(this::convertToBidResponse)
                .toList();
    }
    
    /**
     * Lấy lịch sử nấu giá của một người dùng
     */
    @Transactional(readOnly = true)
    public Page<BidResponse> getBidsByBidder(Integer bidderId, int page, int limit) {
        Pageable pageable = PageRequest.of(page, limit);
        // Sửa tên phương thức repo để có sắp xếp
        Page<Bid> bidPage = bidRepository.findByBidderIdOrderByBidTimeDesc(bidderId, pageable);
        return bidPage.map(this::convertToBidResponse);
    }
    
    /**
     * Chuyển Bid entity thành BidResponse DTO
     */
    private BidResponse convertToBidResponse(Bid bid) {
        return BidResponse.builder()
            .id(bid.getId())
            .auctionId(bid.getAuction().getId())
            .bidderId(bid.getBidder().getId())
            .bidderName(bid.getBidder().getFullName())
            .amount(bid.getAmount())
            .isAutomatic(bid.getIsAutomatic())
            .bidTime(bid.getBidTime())
            .ipAddress(bid.getIpAddress())
            .build();
    }
}
