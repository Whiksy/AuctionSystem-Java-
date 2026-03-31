package com.example.auctionsystem.controller;

import com.example.auctionsystem.dto.response.AuctionResponse;
import com.example.auctionsystem.dto.response.ProductResponse;
import com.example.auctionsystem.dto.response.SoldItemResponse;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.security.SecurityUtils;
import com.example.auctionsystem.service.SellerService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * API Điều Khiển Kênh Người Bán (Seller Controller)
 *
 * Điểm cuối (Endpoints):
 * - GET /api/seller/stats - Lấy thống kê cho người bán
 * - GET /api/seller/products - Lấy sản phẩm của người bán
 * - GET /api/seller/auctions - Lấy các phiên đấu giá của người bán
 * - GET /api/seller/sold-items - Lấy các mặt hàng đã bán
 * - DELETE /api/seller/auctions/{id} - Xóa phiên đấu giá
 * - POST /api/seller/auctions/{id}/end - Kết thúc sớm phiên đấu giá
 * - POST /api/seller/auctions/{id}/relist - Đăng lại phiên đấu giá
 * - POST /api/seller/verify-pickup - Xác nhận giao hàng
 *
 * @author Gemini Code Assist
 * @since 1.0
 */
@RestController
@RequestMapping("/api/seller")
@PreAuthorize("hasRole('SELLER')")
public class SellerController {

    private final SellerService sellerService;
    private final SecurityUtils securityUtils;
    private final LoggerFactory.AppLogger logger = LoggerFactory.getLogger("SellerController");

    public SellerController(SellerService sellerService, SecurityUtils securityUtils) {
        this.sellerService = sellerService;
        this.securityUtils = securityUtils;
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getSellerStats() {
        Integer sellerId = securityUtils.getCurrentUserId();
        logger.info("Lấy thống kê cho người bán", sellerId);
        Map<String, Object> stats = sellerService.getSellerStats(sellerId);
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/products")
    public ResponseEntity<Page<ProductResponse>> getSellerProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "6") int limit,
            @RequestParam(required = false, name = "q") String searchTerm) {
        Integer sellerId = securityUtils.getCurrentUserId();
        Page<ProductResponse> products = sellerService.getSellerProducts(sellerId, page, limit, searchTerm);
        return ResponseEntity.ok(products);
    }

    @GetMapping("/auctions")
    public ResponseEntity<Page<AuctionResponse>> getSellerAuctions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false, name = "q") String searchTerm) {
        Integer sellerId = securityUtils.getCurrentUserId();
        Page<AuctionResponse> auctions = sellerService.getSellerAuctions(sellerId, page, limit, searchTerm);
        return ResponseEntity.ok(auctions);
    }

    @GetMapping("/sold-items")
    public ResponseEntity<Page<SoldItemResponse>> getSoldItems(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false, name = "q") String searchTerm) {
        Integer sellerId = securityUtils.getCurrentUserId();
        Page<SoldItemResponse> items = sellerService.getSoldItems(sellerId, page, limit, searchTerm);
        return ResponseEntity.ok(items);
    }

    @DeleteMapping("/auctions/{id}")
    public ResponseEntity<Void> deleteAuction(@PathVariable Integer id) {
        Integer sellerId = securityUtils.getCurrentUserId();
        sellerService.deleteAuction(id, sellerId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/auctions/{id}/end")
    public ResponseEntity<Map<String, String>> endAuctionEarly(@PathVariable Integer id) {
        Integer sellerId = securityUtils.getCurrentUserId();
        sellerService.endAuctionEarly(id, sellerId);
        return ResponseEntity.ok(Map.of("message", "Đã kết thúc phiên đấu giá."));
    }

    @PostMapping("/auctions/{id}/relist")
    public ResponseEntity<AuctionResponse> relistAuction(@PathVariable Integer id, @RequestBody Map<String, String> body) {
        Integer sellerId = securityUtils.getCurrentUserId();
        String endTimeStr = body.get("endTime");
        AuctionResponse newAuction = sellerService.relistAuction(id, sellerId, endTimeStr);
        return ResponseEntity.ok(newAuction);
    }

    /**
     * Xác nhận giao hàng bằng mã nhận hàng (AP-xxxx)
     */
    @PostMapping("/verify-pickup")
    public ResponseEntity<Map<String, String>> verifyPickup(@RequestBody Map<String, String> body) {
        Integer sellerId = securityUtils.getCurrentUserId();
        String pickupCode = body.get("pickupCode");

        logger.info("Người bán {} xác nhận giao hàng với mã: {}", sellerId, pickupCode);
        sellerService.verifyPickup(pickupCode, sellerId);

        return ResponseEntity.ok(Map.of("message", "Xác nhận giao hàng thành công!"));
    }
}