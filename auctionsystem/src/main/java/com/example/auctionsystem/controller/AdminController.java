package com.example.auctionsystem.controller;

import com.example.auctionsystem.dto.request.UpdateUserRoleRequest;
import com.example.auctionsystem.dto.response.*;
import com.example.auctionsystem.service.AdminService;
import com.example.auctionsystem.service.AuctionService;
import com.example.auctionsystem.service.BiddingService;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * API Điều Khiển Quản Trị (Admin Controller)
 * 
 * Điểm cuối (Endpoints):
 * - GET /api/admin/stats - Lấy thống kê hệ thống
 * - GET /api/admin/users - Lấy danh sách người dùng
 * - PUT /api/admin/users/{id}/status - Cập nhật trạng thái (active/inactive)
 * - PUT /api/admin/users/{id}/role - Cập nhật vai trò
 * - DELETE /api/admin/users/{id} - Xóa người dùng
 * - GET /api/admin/seller-requests - Lấy danh sách yêu cầu làm người bán
 * - POST /api/admin/seller-requests/{id}/approve - Chấp thuận yêu cầu
 * - POST /api/admin/seller-requests/{id}/reject - Từ chối yêu cầu
 * - GET /api/admin/withdrawals - Lấy danh sách yêu cầu rút tiền
 * - POST /api/admin/withdrawals/{id}/process - Xử lý yêu cầu rút tiền
 * - GET /api/admin/products - Lấy toàn bộ sản phẩm
 * - DELETE /api/admin/products/{id} - Xóa sản phẩm
 * - GET /api/admin/auctions - Lấy toàn bộ phiên đấu giá
 * 
 * @author System
 * @since 1.0
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@Slf4j
public class AdminController {
    
    private final AdminService adminService;
    private final AuctionService auctionService;
    private final BiddingService biddingService;
    private final AppLogger logger = LoggerFactory.getLogger("AdminController");

    public AdminController(AdminService adminService, AuctionService auctionService, BiddingService biddingService) {
        this.adminService = adminService;
        this.auctionService = auctionService;
        this.biddingService = biddingService;
    }
    
    /**
     * Lấy thống kê hệ thống
     * GET /api/admin/stats
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getSystemStats() {
        logger.info("Lấy thống kê hệ thống");
        Map<String, Object> stats = adminService.getSystemStats();
        return ResponseEntity.ok(stats);
    }
    
    /**
     * Lấy danh sách tất cả người dùng
     * GET /api/admin/users
     */
    @GetMapping("/users")
    public ResponseEntity<Page<AdminUserResponse>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit) {
        logger.info("Lấy danh sách người dùng");
        Page<AdminUserResponse> userPage = adminService.getAllUsersWithRoles(page, limit);
        return ResponseEntity.ok(userPage);
    }
    
    /**
     * Cập nhật trạng thái người dùng
     * PUT /api/admin/users/{id}/status
     */
    @PutMapping("/users/{id}/status")
    public ResponseEntity<Void> updateUserStatus(@PathVariable Integer id, 
                                                 @RequestParam Boolean isActive) {
        logger.info("Cập nhật trạng thái người dùng", id);
        adminService.updateUserStatus(id, isActive);
        return ResponseEntity.noContent().build();
    }

    /**
     * Cập nhật vai trò người dùng
     * PUT /api/admin/users/{id}/role
     */
    @PutMapping("/users/{id}/role")
    public ResponseEntity<Void> updateUserRole(@PathVariable Integer id, @Valid @RequestBody UpdateUserRoleRequest request) {
        logger.info("Cập nhật vai trò cho người dùng", id);
        adminService.updateUserRole(id, request.getRole());
        return ResponseEntity.noContent().build();
    }

    /**
     * Xóa người dùng
     * DELETE /api/admin/users/{id}
     */
    @DeleteMapping("/users/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Integer id) {
        logger.info("Xóa người dùng", id);
        adminService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Lấy danh sách yêu cầu trở thành người bán
     * GET /api/admin/seller-requests
     */
    @GetMapping("/seller-requests")
    public ResponseEntity<List<SellerRequestResponse>> getSellerRequests() {
        logger.info("Lấy danh sách yêu cầu làm người bán");
        List<SellerRequestResponse> requests = adminService.getSellerRequests();
        return ResponseEntity.ok(requests);
    }

    /**
     * Chấp thuận yêu cầu làm người bán
     * POST /api/admin/seller-requests/{id}/approve
     */
    @PostMapping("/seller-requests/{id}/approve")
    public ResponseEntity<Void> approveSellerRequest(@PathVariable Integer id) {
        logger.info("Chấp thuận yêu cầu làm người bán", id);
        adminService.processSellerRequest(id, true);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/seller-requests/{id}/reject")
    public ResponseEntity<Void> rejectSellerRequest(@PathVariable Integer id) {
        logger.info("Từ chối yêu cầu làm người bán", id);
        adminService.processSellerRequest(id, false);
        return ResponseEntity.noContent().build();
    }

    /**
     * Lấy danh sách yêu cầu rút tiền đang chờ
     * GET /api/admin/withdrawals
     */
    @GetMapping("/withdrawals")
    public ResponseEntity<List<WithdrawalRequestResponse>> getPendingWithdrawals() {
        logger.info("Lấy danh sách yêu cầu rút tiền đang chờ");
        List<WithdrawalRequestResponse> requests = adminService.getPendingWithdrawals();
        return ResponseEntity.ok(requests);
    }

    /**
     * Xử lý yêu cầu rút tiền
     * POST /api/admin/withdrawals/{id}/process
     */
    @PostMapping("/withdrawals/{id}/process")
    public ResponseEntity<Void> processWithdrawal(@PathVariable Integer id, @RequestParam boolean approve) {
        logger.info("Xử lý yêu cầu rút tiền {} với hành động: {}", id, approve ? "APPROVE" : "REJECT");
        adminService.processWithdrawal(id, approve);
        return ResponseEntity.noContent().build();
    }

    /**
     * Lấy toàn bộ sản phẩm trong hệ thống
     * GET /api/admin/products
     */
    @GetMapping("/products")
    public ResponseEntity<Page<AdminProductResponse>> getAllProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit) {
        logger.info("Admin lấy toàn bộ sản phẩm");
        Page<AdminProductResponse> products = adminService.getAllProductsForAdmin(page, limit);
        return ResponseEntity.ok(products);
    }

    /**
     * Admin xóa sản phẩm
     * DELETE /api/admin/products/{id}
     */
    @DeleteMapping("/products/{id}")
    public ResponseEntity<Void> deleteProductByAdmin(@PathVariable Integer id) {
        logger.info("Admin xóa sản phẩm", id);
        adminService.deleteProductByAdmin(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Lấy toàn bộ phiên đấu giá trong hệ thống
     * GET /api/admin/auctions
     */
    @GetMapping("/auctions")
    public ResponseEntity<Page<AuctionResponse>> getAllAuctions(
            @RequestParam(required = false, name = "q") String searchTerm,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit) {
        logger.info("Admin lấy toàn bộ phiên đấu giá với từ khóa: {}", searchTerm);
        Page<AuctionResponse> auctions = adminService.getAllAuctionsForAdmin(searchTerm, page, limit);
        return ResponseEntity.ok(auctions);
    }

    /**
     * Lấy chi tiết phiên đấu giá kèm lịch sử bid
     * GET /api/admin/auctions/{id}
     */
    @GetMapping("/auctions/{id}")
    public ResponseEntity<Map<String, Object>> getAuctionDetails(@PathVariable Integer id) {
        logger.info("Admin lấy chi tiết phiên đấu giá {}", id);
        AuctionResponse auction = auctionService.getAuctionById(id);
        List<BidResponse> bids = biddingService.getBidsByAuction(id);
        Map<String, Object> result = new HashMap<>();
        result.put("auction", auction);
        result.put("bids", bids);
        return ResponseEntity.ok(result);
    }

    /**
     * Admin kết thúc phiên đấu giá
     * POST /api/admin/auctions/{id}/end
     */
    @PostMapping("/auctions/{id}/end")
    public ResponseEntity<Void> endAuctionByAdmin(@PathVariable Integer id) {
        logger.info("Admin yêu cầu kết thúc phiên đấu giá {}", id);
        adminService.endAuctionByAdmin(id);
        return ResponseEntity.noContent().build();
    }
}
