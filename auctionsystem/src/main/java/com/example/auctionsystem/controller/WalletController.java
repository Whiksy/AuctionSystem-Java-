package com.example.auctionsystem.controller;

import com.example.auctionsystem.dto.request.DepositRequest;
import com.example.auctionsystem.dto.request.WithdrawRequest;
import com.example.auctionsystem.dto.response.MomoPaymentResponse;
import com.example.auctionsystem.dto.response.TransactionResponse;
import com.example.auctionsystem.dto.response.WalletStatsResponse;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.security.SecurityUtils;
import com.example.auctionsystem.service.WalletService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/user") // Đổi đường dẫn để khớp với frontend
public class WalletController {

    private final WalletService walletService;
    private final SecurityUtils securityUtils;
    private final LoggerFactory.AppLogger logger = LoggerFactory.getLogger("WalletController");

    public WalletController(WalletService walletService, SecurityUtils securityUtils) {
        this.walletService = walletService;
        this.securityUtils = securityUtils;
    }

    @GetMapping("/balance")
    public ResponseEntity<WalletStatsResponse> getBalanceStats() {
        Integer userId = securityUtils.getCurrentUserId();
        logger.info("Lấy thông tin số dư ví cho người dùng", userId);
        WalletStatsResponse stats = walletService.getBalanceStats(userId);
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/transactions")
    public ResponseEntity<Page<TransactionResponse>> getTransactions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit) {
        Integer userId = securityUtils.getCurrentUserId();
        logger.info("Lấy lịch sử giao dịch cho người dùng", userId);
        Page<TransactionResponse> transactions = walletService.getTransactions(userId, page, limit);
        return ResponseEntity.ok(transactions);
    }

    @PostMapping("/deposit")
    public ResponseEntity<MomoPaymentResponse> deposit(@Valid @RequestBody DepositRequest request) {
        Integer userId = securityUtils.getCurrentUserId();
        logger.info("Tạo yêu cầu nạp tiền cho người dùng", userId);
        MomoPaymentResponse response = walletService.deposit(userId, request.getAmount());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/withdraw")
    public ResponseEntity<Map<String, Object>> withdraw(@Valid @RequestBody WithdrawRequest request) {
        Integer userId = securityUtils.getCurrentUserId();
        logger.info("Tạo yêu cầu rút tiền cho người dùng", userId);
        String message = walletService.withdraw(userId, request.getAmount(), request.getMomoPhoneNumber());
        return ResponseEntity.ok(Map.of("success", true, "message", message));
    }
}