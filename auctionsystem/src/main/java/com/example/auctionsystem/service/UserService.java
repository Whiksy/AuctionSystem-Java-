package com.example.auctionsystem.service;

import com.example.auctionsystem.dto.request.UpdateProfileRequest;
import com.example.auctionsystem.dto.request.VerifyOtpRequest;
import com.example.auctionsystem.dto.response.AuctionResponse;
import com.example.auctionsystem.dto.response.UserResponse;
import com.example.auctionsystem.entity.Auction;
import com.example.auctionsystem.entity.User;
import com.example.auctionsystem.exception.ConflictException;
import com.example.auctionsystem.exception.NotFoundException;
import com.example.auctionsystem.mapper.UserMapper;
import com.example.auctionsystem.repository.ActivityRepository;
import com.example.auctionsystem.repository.AuctionRepository;
import com.example.auctionsystem.repository.UserRepository;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Dịch Vụ Người Dùng (User Service)
 * 
 * Chức năng: Quản lý thông tin người dùng
 * - Lấy hồ sơ người dùng
 * - Cập nhật hồ sơ
 * - Cập nhật token
 * - Xóa tài khoản
 * 
 * @author System
 * @since 1.0
 */
@Service
@Slf4j
public class UserService {
    
    private final UserRepository userRepository;
    private final AuctionRepository auctionRepository;
    private final ActivityRepository activityRepository;
    private final AuctionService auctionService;
    private final UserMapper userMapper;
    private final OtpService otpService;
    private final FileUploadService fileUploadService;
    private final RestTemplate restTemplate;
    private final AppLogger logger = LoggerFactory.getLogger("UserService");
    
    public UserService(
            UserRepository userRepository,
            AuctionRepository auctionRepository,
            ActivityRepository activityRepository,
            AuctionService auctionService,
            UserMapper userMapper,
            OtpService otpService,
            FileUploadService fileUploadService,
            RestTemplate restTemplate
    ) {
        this.userRepository = userRepository;
        this.auctionRepository = auctionRepository;
        this.activityRepository = activityRepository;
        this.auctionService = auctionService;
        this.userMapper = userMapper;
        this.otpService = otpService;
        this.fileUploadService = fileUploadService;
        this.restTemplate = restTemplate;
    }
    
    /**
     * Lấy hồ sơ người dùng
     */
    @Transactional(readOnly = true)
    public UserResponse getUserProfile(Integer userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));
            
        UserResponse response = userMapper.toUserResponse(user);
        if (response.getRoles() == null || response.getRoles().isEmpty()) {
            if (user.getRoles() != null) {
                response.setRoles(user.getRoles().stream()
                        .map(com.example.auctionsystem.entity.Role::getName)
                        .collect(Collectors.toSet()));
            }
        }
        return response;
    }
    
    /**
     * Cập nhật thông tin người dùng
     */
    @Transactional
    public UserResponse updateUserProfile(Integer userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));
        
        // Chỉ cho phép cập nhật các trường không nhạy cảm ở đây
        if (request.getFullName() != null && !request.getFullName().isBlank()) {
            user.setFullName(request.getFullName().trim());
        }
        
        if (request.getAddress() != null) {
            user.setAddress(request.getAddress().trim());
        }

        if (request.getBio() != null) {
            user.setBio(request.getBio().trim());
        }

        if (request.getCity() != null) {
            user.setCity(request.getCity().trim());
        }
        if (request.getCountry() != null) {
            user.setCountry(request.getCountry().trim());
        }
        
        if (request.getAvatar() != null && !request.getAvatar().isEmpty()) {
            String[] parts = request.getAvatar().split(",");
            String base64Data = (parts.length > 1) ? parts[1] : parts[0];
            byte[] avatarBytes = fileUploadService.convertFromBase64(base64Data);
            user.setAvatar(avatarBytes);
        }
        
        User updatedUser = userRepository.save(user);
        logger.info("Cập nhật hồ sơ người dùng thành công", userId);
        
        return userMapper.toUserResponse(updatedUser);
    }
    
    /**
     * Gửi yêu cầu thay đổi số điện thoại (bước 1: gửi OTP)
     */
    @Transactional
    public void requestPhoneChange(Integer userId, String newPhone) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));

        if (newPhone == null || newPhone.trim().isEmpty()) {
            throw new com.example.auctionsystem.exception.ValidationException("Số điện thoại không được để trống", "Phone");
        }

        if (!newPhone.trim().matches("^(0[3|5|7|8|9])+([0-9]{8})$")) {
            throw new com.example.auctionsystem.exception.ValidationException("Số điện thoại không đúng định dạng", "Phone");
        }

        if (userRepository.existsByPhone(newPhone.trim())) {
            throw new ConflictException("Số điện thoại này đã được sử dụng cho tài khoản khác.", "User");
        }

        // Lưu SĐT mới vào trường pending và gửi OTP về email hiện tại của user
        user.setPendingPhone(newPhone.trim());
        otpService.generateAndSendOtp(user, OtpService.OtpAction.CHANGE_PHONE);
        userRepository.save(user);
        logger.info("Người dùng {} yêu cầu đổi SĐT, đã gửi OTP.", userId);
    }

    /**
     * Xác nhận thay đổi số điện thoại (bước 2: xác thực OTP)
     */
    @Transactional
    public UserResponse confirmPhoneChange(Integer userId, String otp) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));

        if (user.getPendingPhone() == null || user.getPendingPhone().isBlank()) {
            throw new NotFoundException("Không có yêu cầu đổi SĐT nào đang chờ.", "User");
        }

        otpService.verifyOtp(user, otp);

        // Cập nhật SĐT chính thức
        user.setPhone(user.getPendingPhone());

        // Xóa dữ liệu tạm
        user.setPendingPhone(null);
        otpService.clearOtp(user);

        User updatedUser = userRepository.save(user);
        logger.info("Người dùng {} đã đổi SĐT thành công.", userId);
        return userMapper.toUserResponse(updatedUser);
    }

    /**
     * Gửi yêu cầu thay đổi Email (bước 1: gửi OTP vào Email mới)
     */
    @Transactional
    public void requestEmailChange(Integer userId, String newEmail) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));

        if (newEmail == null || newEmail.trim().isEmpty()) {
            throw new com.example.auctionsystem.exception.ValidationException("Email không được để trống", "Email");
        }

        if (userRepository.existsByEmail(newEmail.trim())) {
            throw new ConflictException("Email này đã được sử dụng cho tài khoản khác.", "User");
        }

        // Lưu Email mới vào trường pending và gửi OTP về email MỚI
        user.setPendingEmail(newEmail.trim());
        otpService.generateAndSendOtp(user, OtpService.OtpAction.CHANGE_EMAIL, newEmail);
        userRepository.save(user);
        logger.info("Người dùng {} yêu cầu đổi Email sang {}, đã gửi OTP.", userId, newEmail);
    }

    /**
     * Xác nhận thay đổi Email (bước 2: xác thực OTP)
     */
    @Transactional
    public UserResponse confirmEmailChange(Integer userId, String otp) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));

        if (user.getPendingEmail() == null || user.getPendingEmail().isBlank()) {
            throw new NotFoundException("Không có yêu cầu đổi Email nào đang chờ.", "User");
        }

        otpService.verifyOtp(user, otp);

        user.setEmail(user.getPendingEmail());
        user.setPendingEmail(null);
        otpService.clearOtp(user);

        User updatedUser = userRepository.save(user);
        logger.info("Người dùng {} đã đổi Email thành công.", userId);
        return userMapper.toUserResponse(updatedUser);
    }

    /**
     * Lấy thông tin chi tiết người dùng kèm ví
     */
    @Transactional(readOnly = true)
    public UserResponse getUserWithWallet(Integer userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));
            
        UserResponse response = userMapper.toUserResponse(user);
        if (response.getRoles() == null || response.getRoles().isEmpty()) {
            if (user.getRoles() != null) {
                response.setRoles(user.getRoles().stream()
                        .map(com.example.auctionsystem.entity.Role::getName)
                        .collect(Collectors.toSet()));
            }
        }
        return response;
    }
    
    /**
     * Kiểm tra email đã tồn tại
     */
    @Transactional(readOnly = true)
    public boolean isEmailExists(String email) {
        return userRepository.existsByEmail(email);
    }

    /**
     * Gửi yêu cầu trở thành người bán
     */
    @Transactional
    public String requestSellerRole(Integer userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));

        if (user.getRoles().stream().anyMatch(role -> role.getName().equals("SELLER"))) {
            throw new ConflictException("Bạn đã là người bán rồi.", "User");
        }

        if (activityRepository.existsByUserIdAndAction(userId, "REQUEST_SELLER")) {
            throw new ConflictException("Bạn đã gửi yêu cầu rồi. Vui lòng chờ Admin duyệt.", "User");
        }

        com.example.auctionsystem.entity.Activity activity = com.example.auctionsystem.entity.Activity.builder()
                .user(user)
                .action("REQUEST_SELLER")
                .description("User " + user.getFullName() + " requested to become a seller.")
                .build();
        activityRepository.save(activity);

        logger.info("Người dùng {} đã gửi yêu cầu làm người bán.", userId);
        return "Yêu cầu của bạn đã được gửi. Vui lòng chờ Admin duyệt.";
    }

    /**
     * Lấy danh sách các phiên đấu giá người dùng đang tham gia
     */
    @Transactional(readOnly = true)
    public Page<AuctionResponse> getParticipatingAuctions(Integer userId, int page, int limit) {
        logger.info("Đang lấy danh sách đấu giá ĐANG THAM GIA (ACTIVE) cho user {}", userId);
        // Sắp xếp các phiên sắp kết thúc lên đầu
        Pageable pageable = PageRequest.of(page, limit, org.springframework.data.domain.Sort.by("endDate").ascending());
        Page<Auction> auctions = auctionRepository.findAuctionsUserIsBiddingOn(userId, Auction.AuctionStatus.ACTIVE, pageable);
        logger.info("Tìm thấy {} phiên đấu giá ĐANG THAM GIA cho user {}", auctions.getTotalElements(), userId);
        return auctions.map(auctionService::convertToAuctionResponse);
    }

    /**
     * Lấy danh sách các phiên đấu giá người dùng đã thắng
     */
    @Transactional(readOnly = true)
    public Page<AuctionResponse> getWonAuctions(Integer userId, int page, int limit) {
        logger.info("Đang lấy danh sách đấu giá ĐÃ THẮNG cho user {}", userId);
        // Sắp xếp các phiên vừa thắng gần đây nhất lên đầu
        Pageable pageable = PageRequest.of(page, limit, org.springframework.data.domain.Sort.by("endDate").descending());
        Page<Auction> auctions = auctionRepository.findWonAuctionsByUserId(userId, pageable);
        logger.info("Tìm thấy {} phiên đấu giá ĐÃ THẮNG cho user {}", auctions.getTotalElements(), userId);
        return auctions.map(auctionService::convertToAuctionResponse);
    }

    /**
     * Liên kết tài khoản Google bằng Token
     */
    @Transactional
    public UserResponse linkGoogleAccount(String email, String googleIdToken) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));

        if (user.getGoogleId() != null) {
            throw new ConflictException("Tài khoản này đã được liên kết với Google.", "User");
        }

        try {
            // Gọi API Google để giải mã và xác thực Token
            String url = "https://oauth2.googleapis.com/tokeninfo?id_token=" + googleIdToken;
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);

            if (response == null || !response.containsKey("sub")) {
                throw new com.example.auctionsystem.exception.ValidationException("Token Google không hợp lệ.", "Google");
            }

            String googleId = (String) response.get("sub");
            user.setGoogleId(googleId);
            
            User updatedUser = userRepository.save(user);
            logger.info("Người dùng {} đã liên kết Google thành công.", email);
            return userMapper.toUserResponse(updatedUser);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("Tài khoản Google này đã được liên kết với một tài khoản khác trong hệ thống.", "User");
        } catch (Exception e) {
            throw new com.example.auctionsystem.exception.ValidationException("Lỗi xác thực với Google: " + e.getMessage(), "Google");
        }
    }
}
