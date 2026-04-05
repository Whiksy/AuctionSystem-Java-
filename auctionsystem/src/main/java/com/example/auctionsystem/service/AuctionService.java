package com.example.auctionsystem.service;

import com.example.auctionsystem.dto.request.CreateAuctionRequest;
import com.example.auctionsystem.dto.response.AuctionResponse;
import com.example.auctionsystem.entity.Auction;
import com.example.auctionsystem.exception.ConflictException;
import com.example.auctionsystem.entity.Product;
import com.example.auctionsystem.entity.Payment;
import com.example.auctionsystem.repository.ActivityRepository;
import com.example.auctionsystem.repository.PaymentRepository;
import com.example.auctionsystem.exception.NotFoundException;
import com.example.auctionsystem.exception.ForbiddenException;
import com.example.auctionsystem.exception.ValidationException;
import com.example.auctionsystem.repository.AuctionRepository;
import com.example.auctionsystem.repository.ProductRepository;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Dịch Vụ Đấu Giá (Auction Service)
 * 
 * Chức năng: Quản lý phiên đấu giá
 * - Tạo phiên đấu giá mới
 * - Cập nhật trạng thái đấu giá
 * - Kết thúc đấu giá
 * - Tìm đấu giá
 * - Lọc đấu giá
 * 
 * @author System
 * @since 1.0
 */
@Service
@Slf4j
public class AuctionService {
    
    private final AuctionRepository auctionRepository;
    private final ProductRepository productRepository;
    private final PaymentRepository paymentRepository;
    private final ActivityRepository activityRepository;
    private final AppLogger logger = LoggerFactory.getLogger("AuctionService");
    
    public AuctionService(AuctionRepository auctionRepository,
                         ProductRepository productRepository,
                         PaymentRepository paymentRepository,
                         ActivityRepository activityRepository) {
        this.auctionRepository = auctionRepository;
        this.productRepository = productRepository;
        this.paymentRepository = paymentRepository;
        this.activityRepository = activityRepository;
    }
    
    /**
     * Tạo phiên đấu giá mới
     */
    @Transactional
    public AuctionResponse createAuction(CreateAuctionRequest request, Integer sellerId) {
        logger.info("Tạo phiên đấu giá mới", sellerId);
        
        // Kiểm tra sản phẩm
        Product product = productRepository.findById(request.getProductId())
            .orElseThrow(() -> new NotFoundException("Không tìm thấy sản phẩm", "Product"));
        
        // Kiểm tra quyền (chỉ seller có thể tạo auction cho sản phẩm của mình)
        if (!product.getSeller().getId().equals(sellerId)) {
            throw new ForbiddenException("Bạn không có quyền tạo đấu giá cho sản phẩm này", "Auction");
        }
        
        // Kiểm tra ngày hợp lệ
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new ValidationException("Ngày kết thúc phải sau ngày bắt đầu", "Auction");
        }
        
        // Tạo auction mới
        Auction auction = Auction.builder()
            .product(product)
            .seller(product.getSeller())
            .startingPrice(request.getStartingPrice())
            .currentPrice(request.getStartingPrice())
            .startDate(request.getStartDate())
            .endDate(request.getEndDate())
            .reservePrice(request.getReservePrice())
            .minBidIncrement(request.getMinBidIncrement())
            .isAutomatic(request.getIsAutomatic() != null ? request.getIsAutomatic() : false)
            .autoBidAmount(request.getAutoBidAmount())
            .status(Auction.AuctionStatus.ACTIVE)
            .build();
        
        Auction savedAuction = auctionRepository.save(auction);
        logger.info("Tạo phiên đấu giá thành công", savedAuction.getId());
        
        return convertToAuctionResponse(savedAuction);
    }
    
    /**
     * Lấy thông tin đấu giá theo ID
     */
    @Transactional(readOnly = true)
    public AuctionResponse getAuctionById(Integer auctionId) {
        Auction auction = auctionRepository.findById(auctionId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy phiên đấu giá", "Auction"));
        return convertToAuctionResponse(auction);
    }
    
    /**
     * Lấy danh sách đấu giá đang hoạt động
     */
    @Transactional(readOnly = true)
    public List<AuctionResponse> getActiveAuctions() {
        return auctionRepository.findByStatus(Auction.AuctionStatus.ACTIVE)
            .stream()
            .map(this::convertToAuctionResponse)
            .toList();
    }
    
    /**
     * Lấy danh sách đấu giá đã kết thúc (ENDED + PROCESSING)
     */
    @Transactional(readOnly = true)
    public List<AuctionResponse> getEndedAuctions() {
        List<Auction> ended = auctionRepository.findByStatus(Auction.AuctionStatus.ENDED);
        List<Auction> processing = auctionRepository.findByStatus(Auction.AuctionStatus.PROCESSING);
        List<Auction> all = new ArrayList<>(ended);
        all.addAll(processing);
        return all.stream()
            .map(this::convertToAuctionResponse)
            .toList();
    }

    /**
     * Lấy danh sách đấu giá của seller
     */
    @Transactional(readOnly = true)
    public List<AuctionResponse> getAuctionsBySeller(Integer sellerId) {
        return auctionRepository.findBySellerId(sellerId)
            .stream()
            .map(this::convertToAuctionResponse)
            .toList();
    }
    
    /**
     * Tìm kiếm và lọc các phiên đấu giá
     */
    @Transactional(readOnly = true)
    public Page<AuctionResponse> searchAuctions(String query, BigDecimal minPrice, BigDecimal maxPrice, Integer categoryId, String status, Pageable pageable) {
        logger.info("Searching auctions with criteria");

        // Bổ sung: Đảm bảo luôn sắp xếp trạng thái ACTIVE lên đầu nếu REST Controller không truyền sort
        Pageable effectivePageable = pageable;
        if (pageable.getSort() == null || pageable.getSort().isUnsorted()) {
            effectivePageable = org.springframework.data.domain.PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                org.springframework.data.domain.Sort.by(
                    org.springframework.data.domain.Sort.Order.asc("status"), 
                    org.springframework.data.domain.Sort.Order.asc("endDate")
                )
            );
        }

        Specification<Auction> spec = (root, criteriaQuery, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Lọc theo trạng thái
            if (status != null && !status.isEmpty()) {
                if (!"ALL".equalsIgnoreCase(status)) { // Nếu không phải là "ALL" thì mới lọc
                    try {
                        Auction.AuctionStatus auctionStatus = Auction.AuctionStatus.valueOf(status.toUpperCase());
                        predicates.add(criteriaBuilder.equal(root.get("status"), auctionStatus));
                    } catch (IllegalArgumentException e) {
                        logger.warn("Trạng thái đấu giá không hợp lệ, bỏ qua bộ lọc trạng thái: {}", status);
                    }
                }
                // Nếu status là "ALL", không làm gì cả, tức là lấy tất cả.
            } else { // Nếu không có tham số status, mặc định chỉ lấy ACTIVE
                predicates.add(criteriaBuilder.equal(root.get("status"), Auction.AuctionStatus.ACTIVE));
            }

            // Lọc theo từ khóa trong tên hoặc mô tả sản phẩm
            if (query != null && !query.trim().isEmpty()) {
                Predicate namePredicate = criteriaBuilder.like(criteriaBuilder.lower(root.get("product").get("name")), "%" + query.toLowerCase() + "%");
                Predicate descPredicate = criteriaBuilder.like(criteriaBuilder.lower(root.get("product").get("description")), "%" + query.toLowerCase() + "%");
                predicates.add(criteriaBuilder.or(namePredicate, descPredicate));
            }

            // Lọc theo khoảng giá
            if (minPrice != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("currentPrice"), minPrice));
            }
            if (maxPrice != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("currentPrice"), maxPrice));
            }

            // Lọc theo danh mục
            if (categoryId != null) {
                predicates.add(criteriaBuilder.equal(root.get("product").get("category").get("id"), categoryId));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };

        Page<Auction> auctionPage = auctionRepository.findAll(spec, effectivePageable);
        return auctionPage.map(this::convertToAuctionResponse);
    }

    /**
     * Hủy một phiên đấu giá
     */
    @Transactional
    public void cancelAuction(Integer auctionId, Integer sellerId) {
        Auction auction = auctionRepository.findById(auctionId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy phiên đấu giá", "Auction"));

        if (!auction.getSeller().getId().equals(sellerId)) {
            throw new ForbiddenException("Bạn không có quyền hủy phiên đấu giá này.", "Auction");
        }

        if (auction.getStatus() != Auction.AuctionStatus.ACTIVE) {
            throw new ValidationException("Chỉ có thể hủy các phiên đấu giá đang hoạt động.", "Auction");
        }

        if (auction.getTotalBids() > 0) {
            throw new ConflictException("Không thể hủy phiên đấu giá đã có người đặt giá.", "Auction");
        }

        auction.setStatus(Auction.AuctionStatus.CANCELLED);
        auctionRepository.save(auction);
        logger.info("Đã hủy phiên đấu giá {}", auctionId);
    }

    /**
     * Đăng lại một phiên đấu giá đã kết thúc (mặc định 7 ngày)
     */
    @Transactional
    public AuctionResponse relistAuction(Integer auctionId, Integer sellerId) {
        Auction oldAuction = auctionRepository.findById(auctionId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy phiên đấu giá", "Auction"));

        if (!oldAuction.getSeller().getId().equals(sellerId)) {
            throw new ForbiddenException("Bạn không có quyền đăng lại phiên đấu giá này.", "Auction");
        }

        if (oldAuction.getStatus() == Auction.AuctionStatus.ACTIVE) {
            throw new ValidationException("Không thể đăng lại phiên đấu giá đang hoạt động.", "Auction");
        }

        if (oldAuction.getProduct().getStock() <= 0) {
            throw new ValidationException("Sản phẩm đã hết hàng, không thể đăng lại.", "Auction");
        }

        Auction newAuction = Auction.builder()
                .product(oldAuction.getProduct())
                .seller(oldAuction.getSeller())
                .startingPrice(oldAuction.getStartingPrice())
                .currentPrice(oldAuction.getStartingPrice())
                .startDate(LocalDateTime.now().plusMinutes(5))
                .endDate(LocalDateTime.now().plusDays(7))
                .reservePrice(oldAuction.getReservePrice())
                .minBidIncrement(oldAuction.getMinBidIncrement())
                .isAutomatic(false)
                .status(Auction.AuctionStatus.ACTIVE)
                .build();

        Auction saved = auctionRepository.save(newAuction);
        logger.info("Đã đăng lại phiên đấu giá {} thành phiên mới {}", auctionId, saved.getId());
        return convertToAuctionResponse(saved);
    }

    /**
     * Chuyển Auction entity thành AuctionResponse DTO
     */
    public AuctionResponse convertToAuctionResponse(Auction auction) {
        LocalDateTime now = LocalDateTime.now();
        long remainingSeconds = java.time.temporal.ChronoUnit.SECONDS.between(now, auction.getEndDate());
        
        // FIX REALTIME: Nếu đã hết giờ mà DB vẫn đang ACTIVE (chờ Scheduler xử lý), ép hiển thị là PROCESSING
        String displayStatus = auction.getStatus().toString();
        if (auction.getStatus() == Auction.AuctionStatus.ACTIVE && remainingSeconds <= 0) {
            displayStatus = "PROCESSING";
        }

        // Tính toán trạng thái thanh toán để đồng bộ giao diện người mua
        String paymentStatus = "PENDING";
        if (auction.getWinner() != null) {
            boolean isPaid = paymentRepository.existsByAuctionIdAndUserIdAndStatus(
                auction.getId(), auction.getWinner().getId(), Payment.PaymentStatus.SUCCESS);
            
            if (isPaid) {
                paymentStatus = "SUCCESS";
                // Nếu đã giao hàng, ép trạng thái hiển thị thành ENDED
                boolean isDelivered = activityRepository.existsByActionAndTargetTypeAndTargetId("ITEM_DELIVERED", "AUCTION", auction.getId());
                if (isDelivered) {
                    displayStatus = "ENDED";
                } else {
                    displayStatus = "PROCESSING";
                }
            } else {
                paymentStatus = (auction.getStatus() == Auction.AuctionStatus.ENDED) ? "FAILED" : "PENDING";
            }
        }

        List<String> imageUrls = new ArrayList<>();
        if (auction.getProduct().getImages() != null) {
            imageUrls = auction.getProduct().getImages().stream()
                    .filter(img -> img.getImage() != null)
                    .map(img -> {
                        if ("url".equals(img.getImageMimeType())) {
                            return new String(img.getImage(), java.nio.charset.StandardCharsets.UTF_8);
                        }
                        return "data:" + img.getImageMimeType() + ";base64," + Base64.getEncoder().encodeToString(img.getImage());
                    })
                    .toList();
        }

        return AuctionResponse.builder()
            .id(auction.getId())
            .productId(auction.getProduct().getId())
            .productName(auction.getProduct().getName())
            .productDescription(auction.getProduct().getDescription())
            .sellerId(auction.getSeller().getId())
            .sellerName(auction.getSeller().getFullName())
            .startingPrice(auction.getStartingPrice())
            .currentPrice(auction.getCurrentPrice())
            .highestBidderId(auction.getHighestBidder() != null ? auction.getHighestBidder().getId() : null)
            .highestBidderName(auction.getHighestBidder() != null ? auction.getHighestBidder().getFullName() : null)
            .reservePrice(auction.getReservePrice())
            .minBidIncrement(auction.getMinBidIncrement())
            .startDate(auction.getStartDate())
            .endDate(auction.getEndDate())
            .status(displayStatus)
            .totalBids(auction.getTotalBids())
            .winnerId(auction.getWinner() != null ? auction.getWinner().getId() : null)
            .winnerName(auction.getWinner() != null ? auction.getWinner().getFullName() : null)
            .remainingTimeInSeconds(remainingSeconds > 0 ? remainingSeconds : 0)
            .isOngoing(auction.getStatus() == Auction.AuctionStatus.ACTIVE && remainingSeconds > 0)
            .createdAt(auction.getCreatedAt())
            .imageUrls(imageUrls)
            .paymentStatus(paymentStatus)
            .build();
    }
}
