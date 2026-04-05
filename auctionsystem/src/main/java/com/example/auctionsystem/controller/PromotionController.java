package com.example.auctionsystem.controller;

import com.example.auctionsystem.entity.Promotion;
import com.example.auctionsystem.entity.PromotionUsage;
import com.example.auctionsystem.entity.User;
import com.example.auctionsystem.entity.Wallet;
import com.example.auctionsystem.entity.Payment;
import com.example.auctionsystem.repository.PromotionRepository;
import com.example.auctionsystem.repository.PromotionUsageRepository;
import com.example.auctionsystem.repository.UserRepository;
import com.example.auctionsystem.repository.WalletRepository;
import com.example.auctionsystem.repository.PaymentRepository;
import com.example.auctionsystem.dto.request.PromotionRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/promotions")
public class PromotionController {

    private final PromotionRepository promotionRepository;
    private final PromotionUsageRepository promotionUsageRepository;
    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PaymentRepository paymentRepository;

    public PromotionController(PromotionRepository promotionRepository, PromotionUsageRepository promotionUsageRepository, UserRepository userRepository, WalletRepository walletRepository, PaymentRepository paymentRepository) {
        this.promotionRepository = promotionRepository;
        this.promotionUsageRepository = promotionUsageRepository;
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
        this.paymentRepository = paymentRepository;
    }

    // API DÀNH CHO USER: NHẬP MÃ
    @PostMapping("/apply")
    @Transactional
    public ResponseEntity<?> applyPromotion(@RequestBody Map<String, String> request, Principal principal) {
        if (principal == null) return ResponseEntity.status(401).body(Map.of("message", "Vui lòng đăng nhập"));
        
        String code = request.get("code");
        if (code == null || code.isBlank()) return ResponseEntity.badRequest().body(Map.of("message", "Mã không hợp lệ"));

        Promotion promotion = promotionRepository.findByCode(code.toUpperCase())
                .orElseThrow(() -> new RuntimeException("Mã khuyến mãi không tồn tại"));

        if (!promotion.isActive() || promotion.getExpiryDate().isBefore(LocalDateTime.now())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Mã khuyến mãi đã hết hạn hoặc đã bị tắt"));
        }
        if (promotion.getUsedCount() >= promotion.getMaxUses()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Mã khuyến mãi đã đạt giới hạn sử dụng"));
        }

        User user = userRepository.findByEmail(principal.getName()).orElseThrow();
        if (promotionUsageRepository.existsByPromotionIdAndUserId(promotion.getId(), user.getId())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Bạn đã sử dụng mã này rồi"));
        }

        // Lưu lịch sử giao dịch (Hiển thị trong bảng Giao dịch của User)
        Payment payment = Payment.builder()
                .user(user)
                .amount(promotion.getRewardAmount())
                .type(Payment.PaymentType.DEPOSIT)
                .status(Payment.PaymentStatus.SUCCESS)
                .transactionId("PROMO_" + promotion.getCode() + "_" + System.currentTimeMillis())
                .build();
        paymentRepository.save(payment);

        // Cộng tiền vào ví và cập nhật tổng thu (TotalDeposited)
        Wallet wallet = walletRepository.findByUserId(user.getId()).orElseGet(() -> walletRepository.save(Wallet.builder().user(user).build()));
        wallet.setBalance(wallet.getBalance().add(promotion.getRewardAmount()));
        wallet.setTotalDeposited(wallet.getTotalDeposited().add(promotion.getRewardAmount()));
        walletRepository.save(wallet);

        promotion.setUsedCount(promotion.getUsedCount() + 1);
        promotionRepository.save(promotion);
        promotionUsageRepository.save(PromotionUsage.builder().promotion(promotion).user(user).usedAt(LocalDateTime.now()).build());

        return ResponseEntity.ok(Map.of("message", "Áp dụng mã thành công! Đã cộng " + promotion.getRewardAmount() + "đ vào ví."));
    }

    // ================= API DÀNH CHO ADMIN =================
    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Promotion>> getAllPromotions() { return ResponseEntity.ok(promotionRepository.findAll()); }

    @PostMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> createPromotion(@RequestBody PromotionRequest req) {
        if (promotionRepository.findByCode(req.getCode()).isPresent()) return ResponseEntity.badRequest().body(Map.of("message", "Mã code đã tồn tại"));
        Promotion promo = Promotion.builder().code(req.getCode()).rewardAmount(req.getRewardAmount()).maxUses(req.getMaxUses()).usedCount(0).expiryDate(req.getExpiryDate()).isActive(true).build();
        return ResponseEntity.ok(promotionRepository.save(promo));
    }

    @PutMapping("/admin/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updatePromotion(@PathVariable Integer id, @RequestBody PromotionRequest req) {
        Promotion promo = promotionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Mã khuyến mãi không tồn tại"));
        // Kiểm tra nếu đổi mã code mà mã mới đã trùng với mã khác
        if (!promo.getCode().equals(req.getCode()) && promotionRepository.findByCode(req.getCode()).isPresent()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Mã code đã tồn tại"));
        }
        promo.setCode(req.getCode());
        promo.setRewardAmount(req.getRewardAmount());
        promo.setMaxUses(req.getMaxUses());
        promo.setExpiryDate(req.getExpiryDate());
        return ResponseEntity.ok(promotionRepository.save(promo));
    }

    @PostMapping("/admin/{id}/toggle")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> togglePromotion(@PathVariable Integer id) {
        Promotion promo = promotionRepository.findById(id).orElseThrow();
        promo.setActive(!promo.isActive());
        return ResponseEntity.ok(promotionRepository.save(promo));
    }
}