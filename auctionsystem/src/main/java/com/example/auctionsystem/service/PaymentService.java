package com.example.auctionsystem.service;

import com.example.auctionsystem.config.MomoConfig;
import com.example.auctionsystem.dto.response.PaymentResponse;
import com.example.auctionsystem.entity.*;
import com.example.auctionsystem.entity.Wallet;
import com.example.auctionsystem.exception.NotFoundException;
import com.example.auctionsystem.exception.ValidationException;
import com.example.auctionsystem.repository.PaymentRepository;
import com.example.auctionsystem.repository.AuctionRepository;
import com.example.auctionsystem.repository.UserRepository;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.utils.CryptoUtils;
import com.example.auctionsystem.repository.WalletRepository;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.Map;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Dịch Vụ Thanh Toán (Payment Service)
 * 
 * Chức năng: Quản lý thanh toán
 * - Tạo đơn thanh toán
 * - Cập nhật trạng thái thanh toán
 * - Xử lý callback từ MoMo
 * - Làm cấp tục thanh toán thất bại
 * 
 * @author System
 * @since 1.0
 */
@Service
@Slf4j
public class PaymentService {
    
    private final PaymentRepository paymentRepository;
    private final AuctionRepository auctionRepository;
    private final UserRepository userRepository;
    private final WalletService walletService;
    private final WalletRepository walletRepository;
    private final MomoConfig momoConfig;
    private final SimpMessagingTemplate messagingTemplate;
    private final EmailService emailService;
    private final AppLogger logger = LoggerFactory.getLogger("PaymentService");
    
    public PaymentService(PaymentRepository paymentRepository,
                         AuctionRepository auctionRepository,
                         UserRepository userRepository,
                         WalletService walletService,
                         WalletRepository walletRepository,
                         MomoConfig momoConfig,
                         SimpMessagingTemplate messagingTemplate,
                         EmailService emailService
    ) {
        this.paymentRepository = paymentRepository;
        this.auctionRepository = auctionRepository;
        this.userRepository = userRepository;
        this.walletService = walletService;
        this.walletRepository = walletRepository;
        this.momoConfig = momoConfig;
        this.messagingTemplate = messagingTemplate;
        this.emailService = emailService;
    }
    
    /**
     * Tạo đơn thanh toán cho phiên đấu giá thắng
     */
    @Transactional
    public PaymentResponse createPayment(Integer auctionId, Integer userId) {
        logger.info("Tạo đơn thanh toán", userId);
        
        // Kiểm tra phiên đấu giá
        Auction auction = auctionRepository.findById(auctionId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy phiên đấu giá", "Auction"));
        
        // Kiểm tra người dùng là người thắng
        if (!auction.getWinner().getId().equals(userId)) {
            throw new ValidationException("Chỉ người thắng mới có thể thanh toán", "Payment");
        }
        
        // Kiểm tra chưa thanh toán
        if (auction.getStatus() == Auction.AuctionStatus.ENDED) {
            List<Payment> existingPayments = paymentRepository.findByAuctionId(auctionId);
            if (!existingPayments.isEmpty()) {
                throw new ValidationException("Phiên đấu giá này đã được thanh toán rồi", "Payment");
            }
        }
        
        // Tạo đơn thanh toán
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));
        
        Payment payment = Payment.builder()
            .auction(auction)
            .user(user)
            .amount(auction.getCurrentPrice())
            .type(Payment.PaymentType.PAYMENT)
            .status(Payment.PaymentStatus.PENDING)
            .build();
        
        Payment savedPayment = paymentRepository.save(payment);
        logger.info("Tạo đơn thanh toán thành công", savedPayment.getId());
        
        return convertToPaymentResponse(savedPayment);
    }
    
    /**
     * Cập nhật trạng thái thanh toán
     */
    @Transactional
    public PaymentResponse updatePaymentStatus(Integer paymentId, Payment.PaymentStatus status, 
                                               String transactionId, String momoOrderId) {
        Payment payment = paymentRepository.findById(paymentId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy thanh toán", "Payment"));
        
        payment.setStatus(status);
        if (transactionId != null) payment.setTransactionId(transactionId);
        if (momoOrderId != null) payment.setMomoOrderId(momoOrderId);
        
        if (status == Payment.PaymentStatus.SUCCESS) {
            payment.setPaidAt(LocalDateTime.now());
        }
        
        Payment updatedPayment = paymentRepository.save(payment);
        logger.info("Cập nhật trạng thái thanh toán thành công", paymentId);
        
        return convertToPaymentResponse(updatedPayment);
    }
    
    /**
     * Lấy thông tin thanh toán
     */
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentById(Integer paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy thanh toán", "Payment"));
        return convertToPaymentResponse(payment);
    }
    
    /**
     * Lấy thông tin thanh toán theo transactionId (MoMo order ID)
     */
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentByTransactionId(String transactionId) {
        Payment payment = paymentRepository.findByTransactionId(transactionId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy thanh toán", "Payment"));
        return convertToPaymentResponse(payment);
    }

    /**
     * Lấy danh sách thanh toán của người dùng
     */
    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsByUser(Integer userId) {
        return paymentRepository.findByUserId(userId)
            .stream()
            .map(this::convertToPaymentResponse)
            .toList();
    }
    
    /**
     * Xử lý hoàn tiền
     */
    @Transactional
    public void refundPayment(Integer paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy thanh toán", "Payment"));
        
        if (payment.getStatus() != Payment.PaymentStatus.SUCCESS) {
            throw new ValidationException("Chỉ có thể hoàn lại thanh toán đã thành công", "Payment");
        }
        
        payment.setStatus(Payment.PaymentStatus.CANCELLED);
        paymentRepository.save(payment);
        
        // Hoàn tiền vào ví
        walletService.deposit(payment.getUser().getId(), payment.getAmount());
        logger.info("Hoàn tiền thành công", paymentId);
    }
    
    /**
     * Xử lý Instant Payment Notification (IPN) từ Momo
     */
    @Transactional
    public void processMomoIpn(Map<String, Object> payload) {
        logger.info("Bắt đầu xử lý Momo IPN cho orderId: {}", payload.get("orderId"));

        // 1. Xác thực chữ ký
        String signature = (String) payload.get("signature");
        String accessKey = momoConfig.getAccessKey();
        String secretKey = momoConfig.getSecretKey();

        String rawSignature = "accessKey=" + accessKey +
                "&amount=" + payload.get("amount") +
                "&extraData=" + payload.get("extraData") +
                "&message=" + payload.get("message") +
                "&orderId=" + payload.get("orderId") +
                "&orderInfo=" + payload.get("orderInfo") +
                "&orderType=" + payload.get("orderType") +
                "&partnerCode=" + payload.get("partnerCode") +
                "&payType=" + payload.get("payType") +
                "&requestId=" + payload.get("requestId") +
                "&responseTime=" + payload.get("responseTime") +
                "&resultCode=" + payload.get("resultCode") +
                "&transId=" + payload.get("transId");

        String expectedSignature = CryptoUtils.hmacSha256(rawSignature, secretKey);

        if (!expectedSignature.equals(signature)) {
            logger.error("Momo IPN signature mismatch cho orderId: {}", payload.get("orderId"), (Exception) null);
            return; // Bỏ qua nếu chữ ký không hợp lệ
        }

        // 2. Tìm giao dịch trong DB
        String orderId = (String) payload.get("orderId");
        Payment payment = paymentRepository.findByTransactionId(orderId)
                .orElse(null);

        if (payment == null || payment.getStatus() != Payment.PaymentStatus.PENDING) {
            logger.warn("Không tìm thấy giao dịch PENDING hoặc giao dịch đã được xử lý cho orderId: {}", orderId);
            return;
        }

        // 3. Cập nhật trạng thái giao dịch
        Integer resultCode = (Integer) payload.get("resultCode");
        BigDecimal amount = new BigDecimal(payload.get("amount").toString());

        if (resultCode == 0) {
            updatePaymentStatus(payment.getId(), Payment.PaymentStatus.SUCCESS, String.valueOf(payload.get("transId")), orderId);
            logger.info("Momo IPN: Cập nhật giao dịch {} thành CÔNG.", orderId);

            // CỘNG TIỀN VÀO VÍ NGƯỜI DÙNG
            Wallet wallet = walletRepository.findByUserId(payment.getUser().getId())
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy ví cho người dùng " + payment.getUser().getId(), "Wallet"));
            wallet.setBalance(wallet.getBalance().add(amount));
            wallet.setTotalDeposited(wallet.getTotalDeposited().add(amount));
            walletRepository.save(wallet);
            logger.info("Đã cộng {} vào ví của người dùng {}", amount, payment.getUser().getId());
            messagingTemplate.convertAndSend("/queue/wallet-" + payment.getUser().getId(), Map.of("type", "WALLET_UPDATE", "message", "Nạp tiền MoMo thành công!", "isError", false));
        } else {
            payment.setStatus(Payment.PaymentStatus.FAILED);
            payment.setErrorMessage((String) payload.get("message"));
            paymentRepository.save(payment);
            logger.warn("Momo IPN: Cập nhật giao dịch " + orderId + " thành BẠI. Lý do: " + payload.get("message"));
        }
    }

    /**
     * Cho phép người dùng thanh toán lại cho một phiên đấu giá đã thắng.
     */
    @Transactional
    public boolean retryPaymentForWonAuction(Integer auctionId, Integer userId) {
        Auction auction = auctionRepository.findById(auctionId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy phiên đấu giá", "Auction"));

        // Xác thực người dùng là người thắng cuộc
        if (auction.getWinner() == null || !auction.getWinner().getId().equals(userId)) {
            throw new ValidationException("Bạn không phải là người thắng cuộc của phiên đấu giá này.", "Auction");
        }

        // Gọi lại logic thanh toán chính
        boolean paymentSuccess = walletService.payForWonAuction(auctionId);

        if (paymentSuccess) {
            auction.setStatus(Auction.AuctionStatus.PROCESSING);
            auctionRepository.save(auction);
            
            emailService.sendAuctionWinEmail(
                    auction.getWinner().getEmail(), 
                    auction.getWinner().getFullName(), 
                    auction.getProduct().getName(), 
                    auction.getCurrentPrice(), 
                    auction.getId(),
                    auction.getWinner().getAddress()
            );
            messagingTemplate.convertAndSend("/topic/auctions", Map.of("id", auction.getId(), "status", "PROCESSING"));
        }

        return paymentSuccess;
    }

    /**
     * Chuyển Payment entity thành PaymentResponse DTO
     */
    private PaymentResponse convertToPaymentResponse(Payment payment) {
        return PaymentResponse.builder()
            .id(payment.getId())
            .auctionId(payment.getAuction().getId())
            .userId(payment.getUser().getId())
            .amount(payment.getAmount())
            .type(payment.getType().toString())
            .transactionId(payment.getTransactionId())
            .status(payment.getStatus().toString())
            .momoOrderId(payment.getMomoOrderId())
            .errorMessage(payment.getErrorMessage())
            .createdAt(payment.getCreatedAt())
            .paidAt(payment.getPaidAt())
            .build();
    }
}
