package com.example.auctionsystem.service;

import com.example.auctionsystem.dto.response.AuctionResponse;
import com.example.auctionsystem.dto.response.ProductResponse;
import com.example.auctionsystem.dto.response.ProductImageResponse;
import com.example.auctionsystem.dto.response.SoldItemResponse;
import com.example.auctionsystem.entity.Auction;
import com.example.auctionsystem.entity.ProductImage;
import com.example.auctionsystem.entity.Product;
import com.example.auctionsystem.entity.Payment;
import com.example.auctionsystem.exception.ConflictException;
import com.example.auctionsystem.exception.ForbiddenException;
import com.example.auctionsystem.exception.NotFoundException;
import com.example.auctionsystem.exception.ValidationException;
import com.example.auctionsystem.repository.ActivityRepository;
import com.example.auctionsystem.repository.AuctionRepository;
import com.example.auctionsystem.repository.PaymentRepository;
import com.example.auctionsystem.repository.ProductRepository;
import com.example.auctionsystem.logger.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class SellerService {

    private final ProductRepository productRepository;
    private final AuctionRepository auctionRepository;
    private final AuctionService auctionService; // Reuse conversion logic
    private final ActivityRepository activityRepository;
    private final PaymentRepository paymentRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final LoggerFactory.AppLogger logger = LoggerFactory.getLogger("SellerService");

    public SellerService(ProductRepository productRepository, AuctionRepository auctionRepository, AuctionService auctionService, ActivityRepository activityRepository, PaymentRepository paymentRepository, SimpMessagingTemplate messagingTemplate) {
        this.productRepository = productRepository;
        this.auctionRepository = auctionRepository;
        this.auctionService = auctionService;
        this.activityRepository = activityRepository;
        this.paymentRepository = paymentRepository;
        this.messagingTemplate = messagingTemplate;
    }

    public Map<String, Object> getSellerStats(Integer sellerId) {
        long totalProducts = productRepository.countBySellerId(sellerId);
        long activeAuctions = auctionRepository.countBySellerIdAndStatus(sellerId, Auction.AuctionStatus.ACTIVE);
        long completedAuctions = auctionRepository.countBySellerIdAndStatusIn(sellerId,
                java.util.List.of(Auction.AuctionStatus.ENDED, Auction.AuctionStatus.PROCESSING));

        // Tính tổng doanh thu từ các giao dịch nạp (bán hàng) thành công
        List<Payment> payments = paymentRepository.findByUserId(sellerId);
        java.math.BigDecimal totalRevenue = payments.stream()
            .filter(p -> p.getType() == Payment.PaymentType.DEPOSIT && p.getStatus() == Payment.PaymentStatus.SUCCESS && p.getAuction() != null)
            .map(Payment::getAmount)
            .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

        return Map.of(
                "totalProducts", totalProducts,
                "activeAuctions", activeAuctions,
                "completedAuctions", completedAuctions,
                "totalRevenue", totalRevenue
        );
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> getSellerProducts(Integer sellerId, int page, int limit, String searchTerm) {
        Pageable pageable = PageRequest.of(page, limit, Sort.by("createdAt").descending());
        Page<Product> productPage = productRepository.findBySellerIdAndNameContaining(sellerId, searchTerm == null ? "" : searchTerm, pageable);
        return productPage.map(this::convertToProductResponse);
    }

    @Transactional(readOnly = true)
    public Page<AuctionResponse> getSellerAuctions(Integer sellerId, int page, int limit, String searchTerm) {
        // Đồng bộ sắp xếp: Trạng thái ACTIVE lên đầu, sau đó ưu tiên các phiên sắp kết thúc
        Pageable pageable = PageRequest.of(page, limit, Sort.by(Sort.Order.asc("status"), Sort.Order.asc("endDate")));
        Page<Auction> auctionPage = auctionRepository.findBySellerIdAndProductNameContaining(sellerId, searchTerm == null ? "" : searchTerm, pageable);
        // Cần một phương thức convert trong AuctionService
        return auctionPage.map(auction -> auctionService.convertToAuctionResponse(auction));
    }

    @Transactional(readOnly = true)
    public Page<SoldItemResponse> getSoldItems(Integer sellerId, int page, int limit, String searchTerm) {
        Pageable pageable = PageRequest.of(page, limit, Sort.by("endDate").descending());
        Page<Auction> soldAuctionPage = auctionRepository.findSoldItemsBySeller(sellerId, searchTerm == null ? "" : searchTerm, pageable);
        return soldAuctionPage.map(this::convertToSoldItemResponse);
    }

    @Transactional
    public void deleteAuction(Integer auctionId, Integer sellerId) {
        Auction auction = auctionRepository.findById(auctionId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy phiên đấu giá", "Auction"));

        if (!auction.getSeller().getId().equals(sellerId)) {
            throw new ForbiddenException("Bạn không có quyền xóa phiên đấu giá này.", "Auction");
        }

        if (auction.getTotalBids() > 0) {
            throw new ConflictException("Không thể xóa phiên đấu giá đã có người đặt giá.", "Auction");
        }

        // Ghi lại hoạt động
        com.example.auctionsystem.entity.Activity activity = new com.example.auctionsystem.entity.Activity(
                auction.getSeller(), "DELETE_AUCTION", "AUCTION", auctionId,
                "Người bán đã xóa phiên đấu giá '" + auction.getProduct().getName() + "'."
        );
        activityRepository.save(activity);

        auctionRepository.delete(auction);
    }

    @Transactional
    public void endAuctionEarly(Integer auctionId, Integer sellerId) {
        Auction auction = auctionRepository.findById(auctionId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy phiên đấu giá", "Auction"));

        if (!auction.getSeller().getId().equals(sellerId)) {
            throw new ForbiddenException("Bạn không có quyền kết thúc phiên đấu giá này.", "Auction");
        }

        if (auction.getStatus() != Auction.AuctionStatus.ACTIVE) {
            throw new ConflictException("Chỉ có thể kết thúc sớm các phiên đấu giá đang hoạt động.", "Auction");
        }

        // Đặt thời gian kết thúc về hiện tại, Scheduler sẽ tự động xử lý
        auction.setEndDate(LocalDateTime.now());
        auctionRepository.save(auction);

        com.example.auctionsystem.entity.Activity activity = new com.example.auctionsystem.entity.Activity(
                auction.getSeller(), "END_AUCTION_EARLY", "AUCTION", auctionId,
                "Người bán đã kết thúc sớm phiên đấu giá '" + auction.getProduct().getName() + "'."
        );
        activityRepository.save(activity);

        // Gửi thông báo WebSocket để giao diện cập nhật ngay lập tức
        messagingTemplate.convertAndSend("/topic/auctions", Map.of("id", auctionId, "status", "ENDED"));
        logger.info("Người bán {} đã kết thúc sớm phiên đấu giá {}", sellerId, auctionId);
    }

    @Transactional
    public AuctionResponse relistAuction(Integer auctionId, Integer sellerId, String endTimeStr) {
        Auction oldAuction = auctionRepository.findById(auctionId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy phiên đấu giá", "Auction"));
        
        if (!oldAuction.getSeller().getId().equals(sellerId)) {
            throw new ForbiddenException("Bạn không có quyền đăng lại phiên đấu giá này.", "Auction");
        }

        if (oldAuction.getStatus() == Auction.AuctionStatus.ACTIVE) {
            throw new ConflictException("Không thể đăng lại phiên đấu giá đang hoạt động.", "Auction");
        }

        if (oldAuction.getProduct().getStock() <= 0) {
            throw new ConflictException("Sản phẩm đã hết hàng, không thể đăng lại.", "Auction");
        }

        LocalDateTime newEndTime;
        try {
            newEndTime = LocalDateTime.parse(endTimeStr, DateTimeFormatter.ISO_DATE_TIME);
        } catch (Exception e) {
            throw new ValidationException("Định dạng thời gian kết thúc không hợp lệ.", "Auction");
        }

        Auction newAuction = Auction.builder()
                .product(oldAuction.getProduct())
                .seller(oldAuction.getSeller())
                .startingPrice(oldAuction.getStartingPrice())
                .currentPrice(oldAuction.getStartingPrice())
                .startDate(LocalDateTime.now())
                .endDate(newEndTime)
                .status(Auction.AuctionStatus.ACTIVE)
                .minBidIncrement(oldAuction.getMinBidIncrement())
                .reservePrice(oldAuction.getReservePrice())
                .build();

        Auction savedAuction = auctionRepository.save(newAuction);
        logger.info("Người bán {} đã đăng lại phiên đấu giá {} thành phiên mới {}", new Object[]{sellerId, auctionId, savedAuction.getId()});
        return auctionService.convertToAuctionResponse(savedAuction);
    }

    @Transactional
    public void verifyPickup(String pickupCode, Integer sellerId) {
        if (pickupCode == null || !pickupCode.trim().toUpperCase().startsWith("AP-")) {
            throw new ValidationException("Mã nhận hàng không hợp lệ. Mã phải có dạng 'AP-xxxx'.", "Pickup");
        }

        int auctionId;
        try {
            auctionId = Integer.parseInt(pickupCode.trim().toUpperCase().replace("AP-", ""));
        } catch (NumberFormatException e) {
            throw new ValidationException("Mã nhận hàng không hợp lệ.", "Pickup");
        }

        Auction auction = auctionRepository.findById(auctionId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy đơn hàng tương ứng với mã này.", "Auction"));

        if (!auction.getSeller().getId().equals(sellerId)) {
            throw new ForbiddenException("Bạn không phải người bán của đơn hàng này.", "Auction");
        }

        if (auction.getStatus() != Auction.AuctionStatus.PROCESSING) {
            throw new ConflictException("Chỉ có thể xác nhận giao hàng cho các đơn hàng ở trạng thái 'Đang xử lý'.", "Auction");
        }

        // Kiểm tra xem đã xác nhận trước đó chưa
        if (activityRepository.existsByActionAndTargetTypeAndTargetId("ITEM_DELIVERED", "AUCTION", auctionId)) {
            throw new ConflictException("Đơn hàng này đã được xác nhận giao thành công trước đó.", "Auction");
        }

        // Ghi lại hoạt động
        com.example.auctionsystem.entity.Activity activity = new com.example.auctionsystem.entity.Activity(auction.getSeller(), "ITEM_DELIVERED", "AUCTION", auctionId, "Người bán xác nhận đã giao hàng thành công.");
        activityRepository.save(activity);
        logger.info("Đã ghi nhận hoạt động giao hàng thành công cho đấu giá {}", auctionId);

        // Đóng lại vòng đời đấu giá và phát sóng Real-time
        auction.setStatus(Auction.AuctionStatus.ENDED);
        auctionRepository.save(auction);
        messagingTemplate.convertAndSend("/topic/auctions", Map.of("id", auctionId, "status", "ENDED"));
    }

    private ProductResponse convertToProductResponse(Product product) {
        // Đồng bộ logic lấy ảnh từ ProductService
        List<ProductImageResponse> imageResponses = new ArrayList<>();
        if (product.getImages() != null) {
            imageResponses = product.getImages().stream()
                    .map(image -> {
                        String url;
                        if ("url".equals(image.getImageMimeType())) {
                            url = new String(image.getImage(), java.nio.charset.StandardCharsets.UTF_8);
                        } else {
                            String base64Image = Base64.getEncoder().encodeToString(image.getImage());
                            url = "data:" + (image.getImageMimeType() != null ? image.getImageMimeType() : "image/jpeg") + ";base64," + base64Image;
                        }
                        return new ProductImageResponse(image.getId(), url, image.getIsPrimary());
                    }).toList();
        }

        return ProductResponse.builder()
                .id(product.getId()).name(product.getName()).description(product.getDescription())
                .categoryId(product.getCategory().getId()).categoryName(product.getCategory().getName())
                .priceStarting(product.getPriceStarting()).condition(product.getCondition()).brand(product.getBrand())
                .sku(product.getSku()).stock(product.getStock()).isActive(product.getIsActive())
                .sellerId(product.getSeller().getId()).sellerName(product.getSeller().getFullName())
                .sellerRating(product.getSeller().getRating()).createdAt(product.getCreatedAt())
                .images(imageResponses)
                .build();
    }

    private SoldItemResponse convertToSoldItemResponse(Auction auction) {
        boolean isPaid = false;
        if (auction.getWinner() != null) {
            isPaid = paymentRepository.existsByAuctionIdAndUserIdAndStatus(auction.getId(), auction.getWinner().getId(), com.example.auctionsystem.entity.Payment.PaymentStatus.SUCCESS);
        }

        boolean isDelivered = activityRepository.existsByActionAndTargetTypeAndTargetId("ITEM_DELIVERED", "AUCTION", auction.getId());

        String imageUrl = null;
        if (auction.getProduct().getImages() != null && !auction.getProduct().getImages().isEmpty()) {
            ProductImage firstImage = auction.getProduct().getImages().stream()
                    .filter(img -> img.getIsPrimary() != null && img.getIsPrimary())
                    .findFirst()
                    .orElse(auction.getProduct().getImages().get(0));
            
            if (firstImage.getImage() != null) {
                if ("url".equals(firstImage.getImageMimeType())) {
                    imageUrl = new String(firstImage.getImage(), java.nio.charset.StandardCharsets.UTF_8);
                } else {
                    String base64Image = Base64.getEncoder().encodeToString(firstImage.getImage());
                    imageUrl = "data:" + (firstImage.getImageMimeType() != null ? firstImage.getImageMimeType() : "image/jpeg") + ";base64," + base64Image;
                }
            }
        }

        String buyerAvatarUrl = null;
        if (auction.getWinner() != null && auction.getWinner().getAvatar() != null) {
            buyerAvatarUrl = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(auction.getWinner().getAvatar());
        }

        return new SoldItemResponse(
                auction.getId(),
                auction.getProduct().getName(),
                imageUrl,
                auction.getCurrentPrice(), // winning price is the final currentPrice
                auction.getWinner() != null ? auction.getWinner().getFullName() : null,
                auction.getWinner() != null ? auction.getWinner().getEmail() : null,
                auction.getWinner() != null ? auction.getWinner().getPhone() : null,
                auction.getWinner() != null ? auction.getWinner().getAddress() : null,
                buyerAvatarUrl,
                isPaid ? "SUCCESS" : "PENDING",
                isDelivered
        );
    }
}