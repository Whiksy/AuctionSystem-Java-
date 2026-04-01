package com.example.auctionsystem.service;

import com.example.auctionsystem.dto.response.*;
import com.example.auctionsystem.entity.*;
import com.example.auctionsystem.exception.NotFoundException;
import com.example.auctionsystem.repository.*;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import lombok.extern.slf4j.Slf4j;
import java.util.Base64;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Dịch Vụ Quản Trị (Admin Service)
 * 
 * Chức năng: Quản lý hệ thống
 * - Lấy thống kê hệ thống
 * - Quản lý người dùng
 * - Quản lý phiên đấu giá
 * - Quản lý hoạt động
 * 
 * @author System
 * @since 1.0
 */
@Service
@Slf4j
public class AdminService {
    
    private final UserRepository userRepository;
    private final AuctionRepository auctionRepository;
    private final ActivityRepository activityRepository;
    private final RoleRepository roleRepository;
    private final ProductRepository productRepository;
    private final PaymentRepository paymentRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final AuctionService auctionService;
    private final AppLogger logger = LoggerFactory.getLogger("AdminService");
    
    public AdminService(
            UserRepository userRepository,
            AuctionRepository auctionRepository,
            ActivityRepository activityRepository,
            RoleRepository roleRepository,
            ProductRepository productRepository,
            PaymentRepository paymentRepository,
            SimpMessagingTemplate messagingTemplate,
            AuctionService auctionService
    ) {
        this.userRepository = userRepository;
        this.auctionRepository = auctionRepository;
        this.activityRepository = activityRepository;
        this.roleRepository = roleRepository;
        this.productRepository = productRepository;
        this.paymentRepository = paymentRepository;
        this.messagingTemplate = messagingTemplate;
        this.auctionService = auctionService;
    }
    
    /**
     * Lấy thống kê hệ thống
     */
    @Transactional(readOnly = true)
    public java.util.Map<String, Object> getSystemStats() {
        logger.info("Lấy thống kê hệ thống");
        
        Map<String, Object> stats = new java.util.HashMap<>();
        
        // Thống kê người dùng
        long totalUsers = userRepository.count();
        long activeUsers = userRepository.countByIsActiveTrue();
        long inactiveUsers = totalUsers - activeUsers;
        
        // Thống kê phiên đấu giá
        long totalAuctions = auctionRepository.count();
        long activeAuctions = auctionRepository.countByStatus(Auction.AuctionStatus.ACTIVE);
        long endedAuctions = auctionRepository.countByStatus(Auction.AuctionStatus.ENDED);
        
        stats.put("totalUsers", totalUsers);
        stats.put("activeUsers", activeUsers);
        stats.put("inactiveUsers", inactiveUsers);
        stats.put("totalAuctions", totalAuctions);
        stats.put("activeAuctions", activeAuctions);
        stats.put("endedAuctions", endedAuctions);
        
        return stats;
    }
    
    /**
     * Lấy danh sách tất cả người dùng
     */
    @Transactional(readOnly = true)
    public Page<AdminUserResponse> getAllUsersWithRoles(int page, int limit) {
        Pageable pageable = PageRequest.of(page, limit);
        Page<User> userPage = userRepository.findAll(pageable);
        return userPage.map(user -> {
            String roles = user.getRoles().stream()
                    .map(Role::getName)
                    .collect(Collectors.joining(", "));

            String avatarUrl = null;
            if (user.getAvatar() != null && user.getAvatar().length > 0) {
                String avatarStr = new String(user.getAvatar());
                avatarStr = avatarStr.replaceAll("[\\r\\n\\t]", "").trim();
                if (avatarStr.startsWith("\"") && avatarStr.endsWith("\"")) {
                    avatarStr = avatarStr.substring(1, avatarStr.length() - 1);
                }
                if (avatarStr.startsWith("data:image")) {
                    avatarUrl = avatarStr;
                } else {
                    avatarUrl = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(user.getAvatar());
                }
            }
            return new AdminUserResponse(user.getId(), user.getFullName(), user.getEmail(), avatarUrl, user.getIsActive(), roles);
        });
    }
    
    /**
     * Khóa/mở khóa tài khoản người dùng
     */
    @Transactional
    public User updateUserStatus(Integer userId, Boolean isActive) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));
        
        user.setIsActive(isActive);
        User updatedUser = userRepository.save(user);
        logActivity(null, "ADMIN_UPDATE_USER_STATUS", "Admin updated status for user " + userId + " to " + isActive);
        
        logger.info("Cập nhật trạng thái người dùng", userId + " - " + isActive);
        return updatedUser;
    }

    @Transactional
    public void updateUserRole(Integer userId, String roleName) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy vai trò", "Role"));
        
        // Chỉ thêm role nếu người dùng chưa có
        boolean hasRole = user.getRoles().stream().anyMatch(r -> r.getName().equals(roleName));
        if (!hasRole) {
            user.getRoles().add(role);
            userRepository.save(user);
            logActivity(null, "ADMIN_ADD_USER_ROLE", "Admin added role " + roleName + " for user " + userId);
            logger.info("Đã thêm vai trò {} cho người dùng {}", roleName, userId);
        }
    }

    @Transactional
    public void deleteUser(Integer userId) {
        if (!userRepository.existsById(userId)) {
            throw new NotFoundException("Không tìm thấy người dùng", "User");
        }
        userRepository.deleteById(userId);
        logActivity(null, "ADMIN_DELETE_USER", "Admin deleted user " + userId);
        logger.info("Đã xóa người dùng {}", userId);
    }

    @Transactional(readOnly = true)
    public List<SellerRequestResponse> getSellerRequests() {
        List<Activity> activities = activityRepository.findByAction("REQUEST_SELLER");
        return activities.stream().map(activity ->
                new SellerRequestResponse(
                        activity.getId(),
                        activity.getUser().getId(),
                        activity.getUser().getFullName(),
                        activity.getUser().getEmail(),
                        activity.getUser().getAvatar(),
                        activity.getCreatedAt()
                )).collect(Collectors.toList());
    }

    @Transactional
    public void processSellerRequest(Integer activityId, boolean approve) {
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy yêu cầu", "Activity"));
        User user = activity.getUser();
        if (approve) {
            updateUserRole(user.getId(), RoleName.SELLER.name());
            logActivity(null, "ADMIN_APPROVE_SELLER", "Admin approved seller request for user " + user.getId());
        }
        activityRepository.delete(activity);
        logger.info("Đã xử lý yêu cầu làm người bán cho activity {}", activityId);
    }
    
    /**
     * Ghi nhật ký hoạt động
     */
    @Transactional
    public void logActivity(Integer userId, String action, String description) {
        User user = null;
        if (userId != null) {
            user = userRepository.findById(userId)
                .orElse(null); // Admin actions might not have a specific user
        }
        
        Activity activity = Activity.builder()
            .user(user)
            .action(action)
            .description(description)
            .build();
        
        activityRepository.save(activity);
        logger.info("Ghi nhật ký hoạt động", userId + " - " + action);
    }
    
    /**
     * Lấy lịch sử hoạt động của người dùng
     */
    @Transactional(readOnly = true)
    public List<Activity> getUserActivityLog(Integer userId) {
        return activityRepository.findByUserId(userId);
    }

    /**
     * Lấy danh sách yêu cầu rút tiền đang chờ
     */
    @Transactional(readOnly = true)
    public List<WithdrawalRequestResponse> getPendingWithdrawals() {
        List<Payment> payments = paymentRepository.findByTypeAndStatus(Payment.PaymentType.WITHDRAWAL, Payment.PaymentStatus.PENDING);
        return payments.stream().map(p -> new WithdrawalRequestResponse(
                p.getId(),
                p.getAmount(),
                p.getMomoOrderId(), // Storing phone number here
                p.getCreatedAt(),
                p.getUser().getFullName(),
                p.getUser().getEmail()
        )).collect(Collectors.toList());
    }

    /**
     * Xử lý yêu cầu rút tiền
     */
    @Transactional
    public void processWithdrawal(Integer paymentId, boolean approve) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy yêu cầu rút tiền", "Payment"));

        String userTopic = "/queue/wallet-updates-" + payment.getUser().getId();
        if (approve) {
            payment.setStatus(Payment.PaymentStatus.SUCCESS);
            logActivity(null, "ADMIN_APPROVE_WITHDRAWAL", "Admin approved withdrawal request " + paymentId);
            messagingTemplate.convertAndSend(userTopic, Map.of("message", "Yêu cầu rút tiền của bạn đã được chấp thuận.", "isError", false));
            logger.info("Đã chấp thuận yêu cầu rút tiền {}", paymentId);
        } else {
            payment.setStatus(Payment.PaymentStatus.CANCELLED);
            logActivity(null, "ADMIN_REJECT_WITHDRAWAL", "Admin rejected withdrawal request " + paymentId);
            messagingTemplate.convertAndSend(userTopic, Map.of("message", "Yêu cầu rút tiền của bạn đã bị từ chối.", "isError", true));
            logger.warn("Đã từ chối yêu cầu rút tiền {}", paymentId);
        }
        paymentRepository.save(payment);
    }

    /**
     * Lấy toàn bộ sản phẩm cho admin
     */
    @Transactional(readOnly = true)
    public Page<AdminProductResponse> getAllProductsForAdmin(int page, int limit) {
        Pageable pageable = PageRequest.of(page, limit);
        Page<Product> products = productRepository.findAllByOrderByCreatedAtDesc(pageable);
        return products.map(p -> {
            boolean hasActiveAuction = p.getAuctions().stream()
                    .anyMatch(a -> a.getStatus() == Auction.AuctionStatus.ACTIVE);
            return new AdminProductResponse(
                    p.getId(),
                    p.getName(),
                    p.getPriceStarting(),
                    p.getStock(),
                    p.getSeller().getFullName(),
                    p.getIsActive(),
                    hasActiveAuction
            );
        });
    }

    /**
     * Admin xóa sản phẩm
     */
    @Transactional
    public void deleteProductByAdmin(Integer productId) {
        if (!productRepository.existsById(productId)) {
            throw new NotFoundException("Không tìm thấy sản phẩm", "Product");
        }
        // Cần thêm logic kiểm tra sản phẩm có trong phiên đấu giá đang hoạt động không
        productRepository.deleteById(productId);
        logActivity(null, "ADMIN_DELETE_PRODUCT", "Admin deleted product " + productId);
        logger.info("Admin đã xóa sản phẩm {}", productId);
    }

    /**
     * Lấy toàn bộ phiên đấu giá cho admin
     */
    @Transactional(readOnly = true)
    public Page<AuctionResponse> getAllAuctionsForAdmin(String searchTerm, int page, int limit) {
        // Sử dụng lại hàm search của AuctionService, truyền status là null để không lọc theo status
        Pageable pageable = PageRequest.of(page, limit);
        return auctionService.searchAuctions(searchTerm, null, null, null, null, pageable);
    }

    /**
     * Admin kết thúc phiên đấu giá bất kỳ
     */
    @Transactional
    public void endAuctionByAdmin(Integer auctionId) {
        Auction auction = auctionRepository.findById(auctionId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy phiên đấu giá", "Auction"));

        if (auction.getStatus() != Auction.AuctionStatus.ACTIVE) {
            throw new com.example.auctionsystem.exception.ValidationException("Chỉ có thể kết thúc các phiên đấu giá đang hoạt động.", "Auction");
        }

        // Đặt endDate về hiện tại để SchedulerService tự xử lý
        auction.setEndDate(java.time.LocalDateTime.now());
        logActivity(null, "ADMIN_END_AUCTION", "Admin ended auction " + auctionId);
        auctionRepository.save(auction);
        logger.info("Admin đã kết thúc phiên đấu giá {}", auctionId);
    }
}
