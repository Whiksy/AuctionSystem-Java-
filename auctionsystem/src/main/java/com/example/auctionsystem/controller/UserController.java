package com.example.auctionsystem.controller;

import com.example.auctionsystem.dto.request.ConfirmOtpRequest;
import com.example.auctionsystem.dto.request.UpdateProfileRequest;
import com.example.auctionsystem.dto.response.AuctionResponse;
import com.example.auctionsystem.dto.response.UserResponse;
import com.example.auctionsystem.service.UserService;

import jakarta.validation.Valid;

import com.example.auctionsystem.security.SecurityUtils;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import lombok.extern.slf4j.Slf4j;

import com.example.auctionsystem.service.BiddingService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * API Điều Khiển Người Dùng (User Controller)
 * 
 * Điểm cuối (Endpoints):
 * - GET /api/users/profile - Lấy hồ sơ người dùng
 * - PUT /api/users/profile - Cập nhật hồ sơ
 * - POST /api/users/request-seller - Gửi yêu cầu làm người bán
 * - GET /api/users/{id} - Lấy thông tin người dùng khác
 * 
 * @author System
 * @since 1.0
 */
@RestController
@RequestMapping("/api/users")
@Slf4j
public class UserController {
    
    private final UserService userService;
    private final SecurityUtils securityUtils;
    private final BiddingService biddingService;
    private final AppLogger logger = LoggerFactory.getLogger("UserController");
    
    public UserController(UserService userService, SecurityUtils securityUtils, BiddingService biddingService) {
        this.userService = userService;
        this.securityUtils = securityUtils;
        this.biddingService = biddingService;
    }
    
    /**
     * Lấy hồ sơ người dùng hiện tại
     * GET /api/users/profile
     */
    @GetMapping("/profile")
    public ResponseEntity<UserResponse> getUserProfile() {
        Integer userId = securityUtils.getCurrentUserId();
        
        logger.info("Lấy hồ sơ người dùng");
        UserResponse user = userService.getUserProfile(userId);
        return ResponseEntity.ok(user);
    }
    
    /**
     * Cập nhật hồ sơ người dùng
     * PUT /api/users/profile
     */
    @PutMapping("/profile")
    public ResponseEntity<UserResponse> updateUserProfile(@Valid @RequestBody UpdateProfileRequest request) {
        
        Integer userId = securityUtils.getCurrentUserId();
        
        logger.info("Cập nhật hồ sơ người dùng");
        UserResponse user = userService.updateUserProfile(userId, request);
        return ResponseEntity.ok(user);
    }
    
    @PostMapping("/request-phone-change")
    public ResponseEntity<Map<String, String>> requestPhoneChange(@RequestBody Map<String, String> payload) {
        Integer userId = securityUtils.getCurrentUserId();
        userService.requestPhoneChange(userId, payload.get("phone"));
        return ResponseEntity.ok(Map.of("message", "Mã OTP đã được gửi đến email của bạn."));
    }

    @PostMapping("/confirm-phone-change")
    public ResponseEntity<UserResponse> confirmPhoneChange(@Valid @RequestBody ConfirmOtpRequest payload) {
        Integer userId = securityUtils.getCurrentUserId();
        UserResponse response = userService.confirmPhoneChange(userId, payload.getOtp());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/request-email-change")
    public ResponseEntity<Map<String, String>> requestEmailChange(@RequestBody Map<String, String> payload) {
        Integer userId = securityUtils.getCurrentUserId();
        userService.requestEmailChange(userId, payload.get("email"));
        return ResponseEntity.ok(Map.of("message", "Mã OTP đã được gửi đến email MỚI của bạn."));
    }

    @PostMapping("/confirm-email-change")
    public ResponseEntity<UserResponse> confirmEmailChange(@Valid @RequestBody ConfirmOtpRequest payload) {
        Integer userId = securityUtils.getCurrentUserId();
        UserResponse response = userService.confirmEmailChange(userId, payload.getOtp());
        return ResponseEntity.ok(response);
    }

    /**
     * Gửi yêu cầu trở thành người bán
     * POST /api/users/request-seller
     */
    @PostMapping("/request-seller")
    public ResponseEntity<Map<String, Object>> requestSellerRole() {
        Integer userId = securityUtils.getCurrentUserId();
        logger.info("Người dùng yêu cầu trở thành người bán", userId);
        String message = userService.requestSellerRole(userId);
        return ResponseEntity.ok(Map.of("success", true, "message", message));
    }

    /**
     * Lấy lịch sử đặt giá của người dùng hiện tại
     */
    @GetMapping("/bids")
    public ResponseEntity<?> getMyBids(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit) {
        
        Integer userId = securityUtils.getCurrentUserId();
        // Trả về thẳng đối tượng Page (hoặc bọc trong Map tùy theo cách Frontend đọc dữ liệu)
        return ResponseEntity.ok(biddingService.getBidsByBidder(userId, page, limit));
    }


    /**
     * Lấy danh sách các phiên đấu giá người dùng đang tham gia
     * GET /api/users/participating
     */
    @GetMapping("/participating")
    public ResponseEntity<Page<AuctionResponse>> getParticipatingAuctions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit) {
        Integer userId = securityUtils.getCurrentUserId();
        logger.info("Lấy danh sách đấu giá đang tham gia", userId);
        Page<AuctionResponse> auctions = userService.getParticipatingAuctions(userId, page, limit);
        return ResponseEntity.ok(auctions);
    }

    /**
     * Lấy danh sách các phiên đấu giá người dùng đã thắng
     * GET /api/users/won-auctions
     */
    @GetMapping("/won-auctions")
    public ResponseEntity<Page<AuctionResponse>> getWonAuctions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit) {
        Integer userId = securityUtils.getCurrentUserId();
        logger.info("Lấy danh sách đấu giá đã thắng", userId);
        Page<AuctionResponse> auctions = userService.getWonAuctions(userId, page, limit);
        return ResponseEntity.ok(auctions);
    }

    /**
     * Lấy thông tin người dùng khác (ĐỂ XUỐNG CUỐI CÙNG TRÁNH LỖI OVERLAP ROUTE)
     * GET /api/users/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUserById(@PathVariable Integer id) {
        logger.info("Lấy thông tin người dùng", id);
        UserResponse user = userService.getUserProfile(id);
        return ResponseEntity.ok(user);
    }
}
