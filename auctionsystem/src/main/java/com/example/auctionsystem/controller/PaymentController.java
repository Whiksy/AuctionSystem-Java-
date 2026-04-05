package com.example.auctionsystem.controller;

import com.example.auctionsystem.dto.response.PaymentResponse;
import com.example.auctionsystem.service.PaymentService;
import com.example.auctionsystem.security.SecurityUtils;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.List;

/**
 * API Điều Khiển Thanh Toán (Payment Controller)
 * 
 * Điểm cuối (Endpoints):
 * - POST /api/payments/{auctionId} - Tạo đơn thanh toán
 * - POST /api/payments/retry-auction/{auctionId} - Thanh toán lại
 * - GET /api/payments - Lấy danh sách thanh toán của người dùng
 * - POST /api/payments/momo/callback - Xử lý callback từ MoMo
 * 
 * @author System
 * @since 1.0
 */
@RestController
@RequestMapping("/api/payments")
@Slf4j
public class PaymentController {
    
    private final PaymentService paymentService;
    private final SecurityUtils securityUtils;
    private final AppLogger logger = LoggerFactory.getLogger("PaymentController");
    
    public PaymentController(PaymentService paymentService, SecurityUtils securityUtils) {
        this.paymentService = paymentService;
        this.securityUtils = securityUtils;
    }
    
    /**
     * Tạo đơn thanh toán
     * POST /api/payments/{auctionId}
     */
    @PostMapping("/{auctionId}")
    public ResponseEntity<PaymentResponse> createPayment(@PathVariable Integer auctionId) {
        Integer userId = securityUtils.getCurrentUserId();
        
        logger.info("Tạo đơn thanh toán");
        PaymentResponse payment = paymentService.createPayment(auctionId, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(payment);
    }
    
    /**
     * Lấy thông tin thanh toán
     * GET /api/payments/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<PaymentResponse> getPaymentById(@PathVariable Integer id) {
        logger.info("Lấy thông tin thanh toán", id);
        PaymentResponse payment = paymentService.getPaymentById(id);
        return ResponseEntity.ok(payment);
    }
    
    /**
     * Lấy danh sách thanh toán của người dùng
     * GET /api/payments
     */
    @GetMapping
    public ResponseEntity<List<PaymentResponse>> getPaymentsByUser() {
        Integer userId = securityUtils.getCurrentUserId();
        
        logger.info("Lấy danh sách thanh toán");
        List<PaymentResponse> payments = paymentService.getPaymentsByUser(userId);
        return ResponseEntity.ok(payments);
    }
    
    /**
     * Lấy trạng thái thanh toán theo transactionId
     * GET /api/payments/status/{transactionId}
     */
    @GetMapping("/status/{transactionId}")
    public ResponseEntity<PaymentResponse> getPaymentStatus(@PathVariable String transactionId) {
        logger.info("Lấy trạng thái thanh toán theo transactionId", transactionId);
        PaymentResponse payment = paymentService.getPaymentByTransactionId(transactionId);
        return ResponseEntity.ok(payment);
    }

    /**
     * Xử lý callback IPN (Instant Payment Notification) từ MoMo
     * POST /api/payments/ipn
     */
    @PostMapping(value = "/ipn", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> handleMoMoCallback(@RequestBody Map<String, Object> payload) {
        logger.info("Nhận callback từ MoMo");
        paymentService.processMomoIpn(payload);
        return ResponseEntity.ok().build();
    }

    /**
     * Thanh toán lại cho một phiên đấu giá đã thắng nhưng thất bại
     * POST /api/payments/retry-auction/{auctionId}
     */
    @PostMapping("/retry-auction/{auctionId}")
    public ResponseEntity<Map<String, Object>> retryPayment(@PathVariable Integer auctionId) {
        Integer userId = securityUtils.getCurrentUserId();
        logger.info("Người dùng {} yêu cầu thanh toán lại cho đấu giá {}", userId, auctionId);
        boolean success = paymentService.retryPaymentForWonAuction(auctionId, userId);
        if (success) {
            return ResponseEntity.ok(Map.of("success", true, "message", "Thanh toán thành công!"));
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("success", false, "message", "Thanh toán thất bại, vui lòng kiểm tra lại số dư."));
    }
}
