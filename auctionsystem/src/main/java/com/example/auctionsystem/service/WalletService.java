package com.example.auctionsystem.service;

import com.example.auctionsystem.dto.response.MomoPaymentResponse;
import com.example.auctionsystem.dto.response.TransactionResponse;
import com.example.auctionsystem.dto.response.WalletStatsResponse;
import com.example.auctionsystem.entity.Wallet;
import com.example.auctionsystem.entity.Auction;
import com.example.auctionsystem.entity.Payment;
import com.example.auctionsystem.entity.User;
import com.example.auctionsystem.exception.ApiException;
import com.example.auctionsystem.exception.NotFoundException;
import com.example.auctionsystem.exception.ValidationException;
import com.example.auctionsystem.repository.AuctionRepository;
import com.example.auctionsystem.repository.PaymentRepository;
import com.example.auctionsystem.repository.UserRepository;
import com.example.auctionsystem.repository.WalletRepository;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Dịch Vụ Ví Tiền (Wallet Service)
 * 
 * Chức năng: Quản lý ví điện tử của người dùng
 * - Lấy số dư ví
 * - Nạp tiền
 * - Rút tiền
 * - Thanh toán
 * 
 * @author System
 * @since 1.0
 */
@Service
public class WalletService {
    
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final AuctionRepository auctionRepository;
    private final WalletRepository walletRepository;
    private final MomoService momoService;
    private final ProductService productService;
    private final AppLogger logger = LoggerFactory.getLogger("WalletService");
    
    public WalletService(PaymentRepository paymentRepository, UserRepository userRepository, AuctionRepository auctionRepository, WalletRepository walletRepository, MomoService momoService, ProductService productService) {
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.auctionRepository = auctionRepository;
        this.walletRepository = walletRepository;
        this.momoService = momoService;
        this.productService = productService;
    }
    
    /**
     * Lấy thống kê và số dư ví của người dùng
     * PHIÊN BẢN TỐI ƯU: Đọc trực tiếp từ bảng Wallet
     */
    @Transactional
    public WalletStatsResponse getBalanceStats(Integer userId) {
        logger.info("Bắt đầu tính toán số dư và thống kê ví cho user {}", userId);
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseGet(() -> {
                    logger.warn("Không tìm thấy ví cho user {}, tự động tạo mới.", userId);
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));
                    Wallet newWallet = Wallet.builder()
                            .user(user)
                            .balance(BigDecimal.ZERO)
                            .totalDeposited(BigDecimal.ZERO)
                            .totalWithdrawn(BigDecimal.ZERO)
                            .build();
                    return walletRepository.save(newWallet);
                });

        BigDecimal totalSales = paymentRepository.sumAmountByUserIdAndTypeAndStatusAndAuctionIsNotNull(userId, Payment.PaymentType.DEPOSIT, Payment.PaymentStatus.SUCCESS).orElse(BigDecimal.ZERO);
        BigDecimal totalExpense = paymentRepository.sumAmountByUserIdAndTypeAndStatus(userId, Payment.PaymentType.PAYMENT, Payment.PaymentStatus.SUCCESS).orElse(BigDecimal.ZERO)
                .add(wallet.getTotalWithdrawn());

        logger.info("Thống kê ví user {}: Số dư = {} ₫, Tổng thu = {} ₫, Tổng chi = {} ₫", new Object[]{userId, wallet.getBalance(), totalSales, totalExpense});

        return new WalletStatsResponse(wallet.getBalance(), wallet.getTotalDeposited().add(totalSales), totalExpense, totalSales, wallet.getTotalDeposited(), wallet.getTotalWithdrawn());
    }
    
    /**
     * Nạp tiền vào ví
     */
    @Transactional
    public MomoPaymentResponse deposit(Integer userId, BigDecimal amount) {
        if (amount == null || amount.compareTo(new BigDecimal("1000")) < 0 || amount.compareTo(new BigDecimal("1000000000")) > 0) {
            throw new ValidationException("Số tiền nạp phải từ 1.000 ₫ đến 1.000.000.000 ₫", "Amount");
        }

        User user = userRepository.findById(userId).orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));
        String transactionId = "DEP_" + System.currentTimeMillis() + "_" + userId;

        Payment payment = Payment.builder()
                .user(user)
                .amount(amount)
                .type(Payment.PaymentType.DEPOSIT)
                .transactionId(transactionId)
                .status(Payment.PaymentStatus.PENDING)
                .build();
        paymentRepository.save(payment);
        logger.info("Người dùng {} yêu cầu nạp tiền {} (PENDING)", userId, amount);

        MomoPaymentResponse momoResponse = momoService.createDepositRequest(transactionId, amount, user);

        if (momoResponse != null && momoResponse.getPayUrl() != null) {
            payment.setMomoOrderId(momoResponse.getOrderId());
            paymentRepository.save(payment);
            return momoResponse;
        } else {
            String errorMsg = momoResponse != null ? (momoResponse.getLocalMessage() != null ? momoResponse.getLocalMessage() : momoResponse.getMessage()) : "Không xác định";
            throw new ApiException("MoMo từ chối yêu cầu: " + errorMsg);
        }
    }
    
    /**
     * Rút tiền từ ví
     */
    @Transactional
    public String withdraw(Integer userId, BigDecimal amount, String momoPhoneNumber) {
        if (amount == null || amount.compareTo(new BigDecimal("10000")) < 0) {
            throw new ValidationException("Số tiền rút tối thiểu là 10.000 ₫", "Amount");
        }
        if (momoPhoneNumber == null || !momoPhoneNumber.matches("^(0[3|5|7|8|9])+([0-9]{8})$")) {
            throw new ValidationException("Số điện thoại Momo không hợp lệ.", "Phone");
        }

        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy ví của người dùng", "Wallet"));

        if (wallet.getBalance().compareTo(amount) < 0) {
            throw new ValidationException("Số dư không đủ. Số dư hiện tại của bạn là " + wallet.getBalance().toPlainString() + " ₫", "Balance");
        }

        // Trừ tiền trong ví ngay lập tức và đưa vào trạng thái "đóng băng"
        wallet.setBalance(wallet.getBalance().subtract(amount));
        wallet.setTotalWithdrawn(wallet.getTotalWithdrawn().add(amount));
        walletRepository.save(wallet);

        String transactionId = "WDR_" + System.currentTimeMillis() + "_" + userId;

        Payment payment = Payment.builder()
                .user(wallet.getUser())
                .amount(amount)
                .type(Payment.PaymentType.WITHDRAWAL)
                .transactionId(transactionId)
                .status(Payment.PaymentStatus.PENDING)
                .momoOrderId(momoPhoneNumber) // Dùng momoOrderId để lưu SĐT nhận tiền
                .build();
        paymentRepository.save(payment);

        logger.info("Người dùng {} yêu cầu rút {} về SĐT {}. Chờ Admin duyệt.", new Object[]{userId, amount, momoPhoneNumber});
        return "Yêu cầu rút tiền đang chờ Admin xử lý và chuyển khoản.";
    }
    
    /**
     * Tự động thanh toán cho phiên đấu giá đã thắng.
     * Được gọi bởi SchedulerService.
     */
    @Transactional
    public boolean payForWonAuction(Integer auctionId) {
        Auction auction = auctionRepository.findById(auctionId).orElse(null);
        if (auction == null || auction.getWinner() == null) {
            logger.warn("[Auto-Payment] Bỏ qua đấu giá {} vì không có người thắng.", auctionId);
            return false;
        }

        User winner = auction.getWinner();
        User seller = auction.getSeller();

        Wallet winnerWallet = walletRepository.findByUserId(winner.getId())
                .orElseThrow(() -> new NotFoundException("Không tìm thấy ví người thắng", "Wallet"));
        Wallet sellerWallet = walletRepository.findByUserId(seller.getId())
                .orElseThrow(() -> new NotFoundException("Không tìm thấy ví người bán", "Wallet"));
        BigDecimal amount = auction.getCurrentPrice();

        // Chống trừ tiền 2 lần
        if (paymentRepository.existsByAuctionIdAndUserIdAndStatus(auctionId, winner.getId(), Payment.PaymentStatus.SUCCESS)) {
            logger.info("[Auto-Payment] Đấu giá {} đã được thanh toán thành công trước đó.", auctionId);
            return true;
        }

        String buyerTxn = "PAY_" + System.currentTimeMillis() + "_" + winner.getId();

        if (winnerWallet.getBalance().compareTo(amount) >= 0) {
            logger.info("[Auto-Payment] Bắt đầu tính tiền: Người thắng (User {}) có số dư {} >= giá thắng {}.", new Object[]{winner.getId(), winnerWallet.getBalance(), amount});
            
            // Xóa các giao dịch FAILED cũ nếu có
            paymentRepository.deleteByAuctionIdAndUserIdAndStatus(auctionId, winner.getId(), Payment.PaymentStatus.FAILED);

            // Trừ tiền người mua
            winnerWallet.setBalance(winnerWallet.getBalance().subtract(amount));
            winnerWallet.setTotalWithdrawn(winnerWallet.getTotalWithdrawn().add(amount));
            walletRepository.save(winnerWallet);
            Payment buyerPayment = Payment.builder()
                    .auction(auction).user(winner).amount(amount)
                    .type(Payment.PaymentType.PAYMENT).transactionId(buyerTxn)
                    .status(Payment.PaymentStatus.SUCCESS).build();
            paymentRepository.save(buyerPayment);
            logger.info("[Auto-Payment] Đã TRỪ {} từ ví người mua (User {}).", amount, winner.getId());

            // Cộng tiền cho người bán
            sellerWallet.setBalance(sellerWallet.getBalance().add(amount));
            sellerWallet.setTotalDeposited(sellerWallet.getTotalDeposited().add(amount));
            walletRepository.save(sellerWallet);
            String sellerTxn = "SALE_" + System.currentTimeMillis() + "_" + seller.getId();
            Payment sellerPayment = Payment.builder()
                    .auction(auction).user(seller).amount(amount)
                    .type(Payment.PaymentType.DEPOSIT).transactionId(sellerTxn)
                    .status(Payment.PaymentStatus.SUCCESS).build();
            paymentRepository.save(sellerPayment);
            logger.info("[Auto-Payment] Đã CỘNG {} vào ví người bán (Seller {}) từ đấu giá {}.", new Object[]{amount, seller.getId(), auctionId});

            // Trừ tồn kho sản phẩm
            productService.processSale(auctionId);
            logger.info("[Auto-Payment] Giao dịch cho đấu giá {} hoàn tất thành công.", auctionId);
            return true;
        } else {
            logger.warn("[Auto-Payment] Thất bại: Người mua (User {}) chỉ còn {}, không đủ thanh toán {}.", new Object[]{winner.getId(), winnerWallet.getBalance(), amount});
            // Ghi nhận giao dịch thất bại nếu chưa có
            if (!paymentRepository.existsByAuctionIdAndUserIdAndStatus(auctionId, winner.getId(), Payment.PaymentStatus.FAILED)) {
                Payment failedPayment = Payment.builder()
                        .auction(auction).user(winner).amount(amount)
                        .type(Payment.PaymentType.PAYMENT).transactionId(buyerTxn)
                        .status(Payment.PaymentStatus.FAILED)
                        .errorMessage("Số dư không đủ. Vui lòng nạp thêm tiền.")
                        .build();
                paymentRepository.save(failedPayment);
            }
            return false;
        }
    }

    /**
     * Lấy lịch sử giao dịch của người dùng
     */
    @Transactional(readOnly = true)
    public Page<TransactionResponse> getTransactions(Integer userId, int page, int limit) {
        Pageable pageable = PageRequest.of(page, limit, Sort.by("createdAt").descending());
        Page<Payment> payments = paymentRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        return payments.map(this::convertToTransactionResponse);
    }

    private TransactionResponse convertToTransactionResponse(Payment payment) {
        return new TransactionResponse(
                payment.getId(),
                payment.getTransactionId(),
                payment.getMomoOrderId(),
                payment.getAmount(),
                payment.getStatus(),
                payment.getCreatedAt(),
                payment.getType()
        );
    }
}
