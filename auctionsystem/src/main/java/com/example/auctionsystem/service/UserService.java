package com.example.auctionsystem.service;

import com.example.auctionsystem.dto.request.UpdateProfileRequest;
import com.example.auctionsystem.dto.response.AuctionResponse;
import com.example.auctionsystem.dto.response.UserResponse;
import com.example.auctionsystem.entity.Activity;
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

import java.util.List;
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
    private final AppLogger logger = LoggerFactory.getLogger("UserService");
    
    public UserService(
            UserRepository userRepository,
            AuctionRepository auctionRepository,
            ActivityRepository activityRepository,
            AuctionService auctionService,
            UserMapper userMapper
    ) {
        this.userRepository = userRepository;
        this.auctionRepository = auctionRepository;
        this.activityRepository = activityRepository;
        this.auctionService = auctionService;
        this.userMapper = userMapper;
    }
    
    /**
     * Lấy hồ sơ người dùng
     */
    @Transactional(readOnly = true)
    public UserResponse getUserProfile(Integer userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));
        return userMapper.toUserResponse(user);
    }
    
    /**
     * Cập nhật thông tin người dùng
     */
    @Transactional
    public UserResponse updateUserProfile(Integer userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));
        
        if (request.getFullName() != null) user.setFullName(request.getFullName());
        if (request.getPhone() != null) user.setPhone(request.getPhone());
        if (request.getAddress() != null) user.setAddress(request.getAddress());
        if (request.getCity() != null) user.setCity(request.getCity());
        if (request.getCountry() != null) user.setCountry(request.getCountry());
        if (request.getBio() != null) user.setBio(request.getBio());
        
        User updatedUser = userRepository.save(user);
        logger.info("Cập nhật hồ sơ người dùng thành công", userId);
        
        return userMapper.toUserResponse(updatedUser);
    }
    
    /**
     * Lấy thông tin chi tiết người dùng kèm ví
     */
    @Transactional(readOnly = true)
    public UserResponse getUserWithWallet(Integer userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng", "User"));
        return userMapper.toUserResponse(user);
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
        Pageable pageable = PageRequest.of(page, limit);
        Page<Auction> auctions = auctionRepository.findDistinctByBidsBidderIdAndStatus(userId, Auction.AuctionStatus.ACTIVE, pageable);
        return auctions.map(auctionService::convertToAuctionResponse);
    }

    /**
     * Lấy danh sách các phiên đấu giá người dùng đã thắng
     */
    @Transactional(readOnly = true)
    public Page<AuctionResponse> getWonAuctions(Integer userId, int page, int limit) {
        Pageable pageable = PageRequest.of(page, limit);
        Page<Auction> auctions = auctionRepository.findByWinnerIdOrderByEndDateDesc(userId, pageable);
        return auctions.map(auctionService::convertToAuctionResponse);
    }
    
    /**
     * Chuyển User entity thành UserResponse DTO
     */
}
