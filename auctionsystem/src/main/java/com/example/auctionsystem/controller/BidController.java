package com.example.auctionsystem.controller;

import com.example.auctionsystem.dto.request.BidRequest;
import com.example.auctionsystem.dto.response.BidResponse;
import com.example.auctionsystem.service.BiddingService;
import com.example.auctionsystem.security.SecurityUtils;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.Map;

/**
 * API Điều Khiển Đấu Giá (Bid Controller)
 * 
 * Điểm cuối (Endpoints):
 * - POST /api/bids - Tạo lượt nấu giá
 * - GET /api/bids/auction/{auctionId} - Lấy lịch sử nấu giá
 * - GET /api/bids/user - Lấy lồi sử nấu giá của người dùng
 * 
 * @author System
 * @since 1.0
 */
@RestController
@RequestMapping("/api/bids")
@Slf4j
public class BidController {
    
    private final BiddingService biddingService;
    private final SecurityUtils securityUtils;
    private final SimpMessagingTemplate messagingTemplate;
    private final AppLogger logger = LoggerFactory.getLogger("BidController");
    
    public BidController(BiddingService biddingService, SecurityUtils securityUtils, SimpMessagingTemplate messagingTemplate) {
        this.biddingService = biddingService;
        this.securityUtils = securityUtils;
        this.messagingTemplate = messagingTemplate;
    }
    
    /**
     * Tạo lượt nấu giá
     * POST /api/bids
     */
    @PostMapping
    public ResponseEntity<BidResponse> placeBid(@Valid @RequestBody BidRequest request, 
                                               HttpServletRequest httpRequest) {
        Integer bidderId = securityUtils.getCurrentUserId();
        
        String ipAddress = getIpAddress(httpRequest);
        
        logger.info("Tạo lượt nấu giá", bidderId);
        BidResponse bid = biddingService.placeBid(request, bidderId, ipAddress);
        
        // Gửi thông báo WebSocket tới tất cả client đang xem
        Map<String, Object> wsPayload = new HashMap<>();
        wsPayload.put("auctionId", bid.getAuctionId());
        wsPayload.put("bidAmount", bid.getAmount());
        wsPayload.put("bidderName", bid.getBidderName());
        wsPayload.put("bidderId", bid.getBidderId());
        messagingTemplate.convertAndSend("/topic/bids", wsPayload);

        return ResponseEntity.status(HttpStatus.CREATED).body(bid);
    }
    
    /**
     * Lấy lịch sử nấu giá của một phiên đấu giá
     * GET /api/bids/auction/{auctionId}
     */
    @GetMapping("/auction/{auctionId}")
    public ResponseEntity<Page<BidResponse>> getBidsByAuction(@PathVariable Integer auctionId,
                                                              @RequestParam(defaultValue = "0") int page,
                                                              @RequestParam(defaultValue = "10") int limit) {
        logger.info("Lấy lịch sử nấu giá", auctionId);
        Page<BidResponse> bids = biddingService.getBidsByAuction(auctionId, page, limit);
        return ResponseEntity.ok(bids);
    }
    
    /**
     * Lấy lịch sử nấu giá của người dùng
     * GET /api/bids/user
     */
    @GetMapping("/user")
    public ResponseEntity<Page<BidResponse>> getBidsByUser(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit) {
        Integer bidderId = securityUtils.getCurrentUserId();
        
        logger.info("Lấy lịch sử nấu giá của người dùng");
        Page<BidResponse> bids = biddingService.getBidsByBidder(bidderId, page, limit);
        return ResponseEntity.ok(bids);
    }
    
    /**
     * Lấy IP address từ request
     */
    private String getIpAddress(HttpServletRequest request) {
        String ipAddress = request.getHeader("X-Forwarded-For");
        if (ipAddress == null || ipAddress.isEmpty()) {
            ipAddress = request.getRemoteAddr();
        }
        return ipAddress;
    }
}
