package com.example.auctionsystem.controller;

import com.example.auctionsystem.dto.request.CreateAuctionRequest;
import com.example.auctionsystem.dto.response.AuctionResponse;
import com.example.auctionsystem.service.AuctionService;

import jakarta.validation.Valid;

import com.example.auctionsystem.security.SecurityUtils;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

/**
 * API Điều Khiển Đấu Giá (Auction Controller)
 * 
 * Điểm cuối (Endpoints):
 * - GET /api/auctions - Lấy danh sách đấu giá
 * - GET /api/auctions/{id} - Lấy thông tin đấu giá
 * - POST /api/auctions - Tạo phiên đấu giá mới
 * - POST /api/auctions/{id}/relist - Đăng lại phiên đấu giá
 * - GET /api/auctions/seller/{sellerId} - Lấy đấu giá của seller
 * 
 * @author System
 * @since 1.0
 */
@RestController
@RequestMapping("/api/auctions")
@Slf4j
public class AuctionController {
    
    private final AuctionService auctionService;
    private final SecurityUtils securityUtils;
    private final SimpMessagingTemplate messagingTemplate;
    private final AppLogger logger = LoggerFactory.getLogger("AuctionController");
    
    public AuctionController(AuctionService auctionService, SecurityUtils securityUtils, SimpMessagingTemplate messagingTemplate) {
        this.auctionService = auctionService;
        this.securityUtils = securityUtils;
        this.messagingTemplate = messagingTemplate;
    }
    
    /**
     * Lấy danh sách đấu giá đang hoạt động
     * GET /api/auctions
     */
    @GetMapping
    public ResponseEntity<List<AuctionResponse>> getAllActiveAuctions() {
        logger.info("Lấy danh sách đấu giá");
        List<AuctionResponse> auctions = auctionService.getActiveAuctions();
        return ResponseEntity.ok(auctions);
    }
    
    /**
     * Lấy danh sách đấu giá đã kết thúc
     * GET /api/auctions/ended
     */
    @GetMapping("/ended")
    public ResponseEntity<List<AuctionResponse>> getEndedAuctions() {
        logger.info("Lấy danh sách đấu giá đã kết thúc");
        List<AuctionResponse> auctions = auctionService.getEndedAuctions();
        return ResponseEntity.ok(auctions);
    }

    /**
     * Lấy thông tin đấu giá theo ID
     * GET /api/auctions/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<AuctionResponse> getAuctionById(@PathVariable Integer id) {
        logger.info("Lấy thông tin đấu giá", id);
        AuctionResponse auction = auctionService.getAuctionById(id);
        return ResponseEntity.ok(auction);
    }
    
    /**
     * Tạo phiên đấu giá mới
     * POST /api/auctions
     */
    @PostMapping
    public ResponseEntity<AuctionResponse> createAuction(@Valid @RequestBody CreateAuctionRequest request) {
        Integer sellerId = securityUtils.getCurrentUserId();
        
        logger.info("Tạo phiên đấu giá mới");
        AuctionResponse auction = auctionService.createAuction(request, sellerId);

        // Gửi thông báo WebSocket tới tất cả client với payload có cấu trúc
        Map<String, Object> payload = new HashMap<>();
        payload.put("type", "NEW_AUCTION");
        payload.put("data", auction);
        logger.info("Gửi WebSocket NEW_AUCTION: {}", payload);
        messagingTemplate.convertAndSend("/topic/auctions", payload);

        return ResponseEntity.status(HttpStatus.CREATED).body(auction);
    }

    /**
     * Lấy đấu giá của seller
     * GET /api/auctions/seller/{sellerId}
     */
    @GetMapping("/seller/{sellerId}")
    public ResponseEntity<List<AuctionResponse>> getAuctionsBySeller(@PathVariable Integer sellerId) {
        logger.info("Lấy đấu giá của seller", sellerId);
        List<AuctionResponse> auctions = auctionService.getAuctionsBySeller(sellerId);
        return ResponseEntity.ok(auctions);
    }

    /**
     * Tìm kiếm và lọc đấu giá
     * GET /api/auctions/search
     */
    @GetMapping("/search")
    public ResponseEntity<Page<AuctionResponse>> searchAuctions(
            @RequestParam(required = false, name = "q") String query,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false, name = "category") Integer categoryId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int limit) {
        logger.info("Tìm kiếm đấu giá với các tiêu chí");
        Pageable pageable = PageRequest.of(page, limit);
        // Mặc định chỉ tìm các phiên đang ACTIVE nếu không có status được cung cấp, để khớp với logic cũ của frontend
        String searchStatus = (status == null || status.isEmpty()) ? "ACTIVE" : status;
        Page<AuctionResponse> auctionPage = auctionService.searchAuctions(query, minPrice, maxPrice, categoryId, searchStatus, pageable);
        return ResponseEntity.ok(auctionPage);
    }
}
