package com.example.auctionsystem.service;

import com.example.auctionsystem.dto.response.*;
import com.example.auctionsystem.entity.*;
import com.example.auctionsystem.exception.NotFoundException;
import com.example.auctionsystem.repository.*;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import lombok.extern.slf4j.Slf4j;
import java.util.Base64;
import jakarta.persistence.EntityManager;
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
    private final EntityManager entityManager;
    private final AppLogger logger = LoggerFactory.getLogger("AdminService");
    
    public AdminService(
            UserRepository userRepository,
            AuctionRepository auctionRepository,
            ActivityRepository activityRepository,
            RoleRepository roleRepository,
            ProductRepository productRepository,
            PaymentRepository paymentRepository,
            SimpMessagingTemplate messagingTemplate,
            AuctionService auctionService,
            EntityManager entityManager
    ) {
        this.userRepository = userRepository;
        this.auctionRepository = auctionRepository;
        this.activityRepository = activityRepository;
        this.roleRepository = roleRepository;
        this.productRepository = productRepository;
        this.paymentRepository = paymentRepository;
        this.messagingTemplate = messagingTemplate;
        this.auctionService = auctionService;
        this.entityManager = entityManager;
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
        
        long totalProducts = productRepository.count();
        
        // Tính tổng doanh thu toàn hệ thống
        List<Payment> allPayments = paymentRepository.findAll();
        java.math.BigDecimal totalRevenue = allPayments.stream()
            .filter(p -> p.getType() == Payment.PaymentType.PAYMENT && p.getStatus() == Payment.PaymentStatus.SUCCESS)
            .map(Payment::getAmount)
            .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        
        stats.put("totalUsers", totalUsers);
        stats.put("activeUsers", activeUsers);
        stats.put("inactiveUsers", inactiveUsers);
        stats.put("totalAuctions", totalAuctions);
        stats.put("activeAuctions", activeAuctions);
        stats.put("endedAuctions", endedAuctions);
        stats.put("totalProducts", totalProducts);
        stats.put("totalRevenue", totalRevenue);
        
        // 1. Bổ sung dữ liệu Hoạt động gần đây (5 hoạt động mới nhất)
        try {
            org.springframework.data.domain.Page<Activity> recentActivityPage = activityRepository.findAll(
                org.springframework.data.domain.PageRequest.of(0, 5, org.springframework.data.domain.Sort.by("createdAt").descending())
            );
            java.util.List<java.util.Map<String, Object>> activitiesList = recentActivityPage.getContent().stream().map(a -> {
                java.util.Map<String, Object> map = new java.util.HashMap<>();
                map.put("action", a.getAction());
                map.put("description", a.getDescription());
                map.put("createdAt", a.getCreatedAt());
                return map;
            }).collect(java.util.stream.Collectors.toList());
            stats.put("activity", activitiesList);
        } catch (Exception e) {
            logger.error("Lỗi khi lấy danh sách hoạt động gần đây", e);
        }

        // 2. Bổ sung dữ liệu Phiên đấu giá kết thúc gần đây (5 phiên mới nhất)
        try {
            org.springframework.data.domain.Page<com.example.auctionsystem.dto.response.AuctionResponse> recentEndedAuctions = 
                auctionService.searchAuctions(null, null, null, null, "ENDED", 
                    org.springframework.data.domain.PageRequest.of(0, 5, org.springframework.data.domain.Sort.by("endDate").descending()));
            stats.put("recentEnded", recentEndedAuctions.getContent());
        } catch (Exception e) {
            logger.error("Lỗi khi lấy danh sách phiên kết thúc", e);
        }

        // 3. Bổ sung dữ liệu vẽ Biểu đồ tròn Trạng thái
        java.util.List<java.util.Map<String, Object>> statusChart = new java.util.ArrayList<>();
        statusChart.add(java.util.Map.of("Status", "Đang diễn ra", "Count", activeAuctions));
        statusChart.add(java.util.Map.of("Status", "Đã kết thúc", "Count", endedAuctions));
        long cancelledAuctions = totalAuctions - activeAuctions - endedAuctions;
        statusChart.add(java.util.Map.of("Status", "Hủy/Khác", "Count", cancelledAuctions > 0 ? cancelledAuctions : 0));
        stats.put("statusChart", statusChart);

        return stats;
    }
    
    /**
     * Lấy danh sách tất cả người dùng
     */
    @Transactional(readOnly = true)
    public Page<AdminUserResponse> getAllUsersWithRoles(int page, int limit) {
        // Sắp xếp người dùng mới nhất lên đầu
        Pageable pageable = PageRequest.of(page, limit, org.springframework.data.domain.Sort.by("createdAt").descending());
        Page<User> userPage = userRepository.findAll(pageable);
        return userPage.map(user -> {
            String roles = user.getRoles().stream()
                    .map(Role::getName)
                    .collect(Collectors.joining(", "));

            String avatarUrl = null;
            if (user.getAvatar() != null && user.getAvatar().length > 0) {
                avatarUrl = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(user.getAvatar());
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
        
        boolean isTargetAdmin = user.getRoles().stream().anyMatch(r -> r.getName().equals("ADMIN"));
        if (isTargetAdmin && !isActive) {
            throw new com.example.auctionsystem.exception.ForbiddenException("Không thể khóa tài khoản của Quản trị viên (ADMIN)", "User");
        }
        
        user.setIsActive(isActive);
        User updatedUser = userRepository.save(user);
        logActivity(null, "ADMIN_UPDATE_USER_STATUS", "Admin updated status for user " + userId + " to " + isActive);
        
        if (!isActive) {
            // Đẩy thông báo WebSocket realtime để ép người dùng bị khóa văng ra khỏi hệ thống
            messagingTemplate.convertAndSend("/queue/notifications-" + userId, 
                java.util.Map.of("type", "ACCOUNT_LOCKED", "message", "Tài khoản của bạn đã bị khóa bởi Quản trị viên.", "isError", true));
        }
        
        logger.info("Cập nhật trạng thái người dùng", userId + " - " + isActive);
        return updatedUser;
    }

    @Transactional
    public void updateUserRole(Integer userId, String roleName) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));
        
        boolean isTargetAdmin = user.getRoles().stream().anyMatch(r -> r.getName().equals("ADMIN"));
        if (isTargetAdmin) {
            throw new com.example.auctionsystem.exception.ForbiddenException("Không thể thay đổi vai trò của Quản trị viên (ADMIN)", "User");
        }

        if ("ADMIN".equalsIgnoreCase(roleName)) {
            throw new com.example.auctionsystem.exception.ForbiddenException("Không thể cấp quyền Quản trị viên (ADMIN) qua chức năng này", "User");
        }

        // Tăng cường tính ổn định: Quét cả tên gốc lẫn tiền tố ROLE_ để tránh lỗi mapping Spring Security
        Role role = roleRepository.findByName(roleName)
                .orElseGet(() -> roleRepository.findByName("ROLE_" + roleName)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy vai trò " + roleName, "Role")));
        
        try {
            // Chuẩn OOP Enterprise: Gán đè toàn bộ Collection mới để ép Hibernate thực thi quá trình làm mới (DELETE toàn bộ -> INSERT)
            java.util.Set<Role> newRoles = new java.util.HashSet<>();
            newRoles.add(role);
            user.setRoles(newRoles);
            
            userRepository.save(user);
        } catch (Exception e) {
            logger.error("Lỗi 500 khi cập nhật Role cho User " + userId, e);
            throw new RuntimeException("Lỗi Database khi cập nhật quyền: " + e.getMessage());
        }

        // Tự động dọn dẹp các yêu cầu nâng cấp Seller nếu có (đảm bảo logic CRUD đồng bộ)
        if ("SELLER".equalsIgnoreCase(roleName)) {
            List<Activity> pendingRequests = activityRepository.findByUserId(userId).stream()
                    .filter(a -> "REQUEST_SELLER".equals(a.getAction()))
                    .collect(Collectors.toList());
            if (!pendingRequests.isEmpty()) {
                activityRepository.deleteAll(pendingRequests);
            }
        }

        logActivity(null, "ADMIN_UPDATE_USER_ROLE", "Admin updated role to " + roleName + " for user " + userId);
        logger.info("Đã cập nhật vai trò {} cho người dùng {}", roleName, userId);
        
        // Bắn tín hiệu realtime để ép tài khoản bị đổi quyền tự đăng xuất và cập nhật lại Token mới
        messagingTemplate.convertAndSend("/queue/notifications-" + userId, 
            java.util.Map.of("type", "ROLE_UPDATED", "message", "Quản trị viên đã thay đổi quyền của bạn thành " + roleName + ". Hệ thống sẽ tự động đăng xuất để áp dụng thay đổi.", "isError", false));
    }

    @Transactional
    public void deleteUser(Integer userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));
                
        boolean isTargetAdmin = user.getRoles().stream().anyMatch(r -> r.getName().equals("ADMIN"));
        if (isTargetAdmin) {
            throw new com.example.auctionsystem.exception.ForbiddenException("Không thể xóa tài khoản Quản trị viên (ADMIN)", "User");
        }
        
        userRepository.delete(user);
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
        
        // Xóa yêu cầu khỏi bảng Activity trước để tránh xung đột Hibernate Context
        activityRepository.delete(activity);
        
        if (approve) {
            updateUserRole(user.getId(), "SELLER");
            logActivity(null, "ADMIN_APPROVE_SELLER", "Admin approved seller request for user " + user.getId());
        } else {
            logActivity(null, "ADMIN_REJECT_SELLER", "Admin rejected seller request for user " + user.getId());
        }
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

        String userTopic = "/queue/wallet-" + payment.getUser().getId();
        if (approve) {
            payment.setStatus(Payment.PaymentStatus.SUCCESS);
            logActivity(null, "ADMIN_APPROVE_WITHDRAWAL", "Admin approved withdrawal request " + paymentId);
            messagingTemplate.convertAndSend(userTopic, Map.of("type", "WALLET_UPDATE", "message", "Yêu cầu rút tiền của bạn đã được Admin chấp thuận.", "isError", false));
            logger.info("Đã chấp thuận yêu cầu rút tiền {}", paymentId);
        } else {
            payment.setStatus(Payment.PaymentStatus.CANCELLED);
            logActivity(null, "ADMIN_REJECT_WITHDRAWAL", "Admin rejected withdrawal request " + paymentId);
            messagingTemplate.convertAndSend(userTopic, Map.of("type", "WALLET_UPDATE", "message", "Yêu cầu rút tiền của bạn đã bị từ chối.", "isError", true));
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
        // Đồng bộ sắp xếp: ACTIVE lên đầu, sau đó là các phiên sắp kết thúc
        Pageable pageable = PageRequest.of(page, limit, org.springframework.data.domain.Sort.by(
            org.springframework.data.domain.Sort.Order.asc("status"),
            org.springframework.data.domain.Sort.Order.asc("endDate")
        ));
        return auctionService.searchAuctions(searchTerm, null, null, null, "ALL", pageable);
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
        messagingTemplate.convertAndSend("/topic/auctions", Map.of("id", auctionId, "status", "ENDED"));
        logger.info("Admin đã kết thúc phiên đấu giá {}", auctionId);
    }
}
