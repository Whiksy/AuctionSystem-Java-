package com.example.auctionsystem.service;

import com.example.auctionsystem.dto.request.CreateProductRequest;
import com.example.auctionsystem.dto.request.UpdateProductRequest;
import com.example.auctionsystem.dto.response.ProductImageResponse;
import com.example.auctionsystem.dto.response.ProductResponse;
import com.example.auctionsystem.entity.ProductImage;
import com.example.auctionsystem.entity.Product;
import com.example.auctionsystem.entity.Category;
import com.example.auctionsystem.entity.User;
import com.example.auctionsystem.exception.ConflictException;
import com.example.auctionsystem.exception.NotFoundException;
import com.example.auctionsystem.exception.ForbiddenException;
import com.example.auctionsystem.repository.ProductImageRepository;
import com.example.auctionsystem.repository.ProductRepository;
import com.example.auctionsystem.repository.CategoryRepository;
import com.example.auctionsystem.repository.UserRepository;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.criteria.Predicate;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Dịch Vụ Sản Phẩm (Product Service)
 * 
 * Chức năng: Quản lý sản phẩm
 * - Tạo sản phẩm mới
 * - Cập nhật sản phẩm
 * - Xóa sản phẩm
 * - Tìm sản phẩm
 * - Lọc sản phẩm theo category
 * 
 * @author System
 * @since 1.0
 */
@Service
@Slf4j
public class ProductService {
    
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final ProductImageRepository productImageRepository;
    private final FileUploadService fileUploadService;
    private final AppLogger logger = LoggerFactory.getLogger("ProductService");
    
    @Autowired
    public ProductService(ProductRepository productRepository,
                         CategoryRepository categoryRepository,
                         UserRepository userRepository,
                         ProductImageRepository productImageRepository,
                         FileUploadService fileUploadService
    ) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.productImageRepository = productImageRepository;
        this.fileUploadService = fileUploadService;
    }
    
    /**
     * Tạo sản phẩm mới
     */
    @Transactional
    public ProductResponse createProduct(CreateProductRequest request, Integer sellerId) {
        logger.info("Tạo sản phẩm mới", sellerId);
        
        // Kiểm tra seller
        User seller = userRepository.findById(sellerId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy seller", "User"));
        
        // Kiểm tra category
        Category category = categoryRepository.findById(request.getCategoryId())
            .orElseThrow(() -> new NotFoundException("Không tìm thấy danh mục", "Category"));
        
        // Tạo product mới
        Product product = Product.builder()
            .name(request.getName())
            .description(request.getDescription())
            .category(category)
            .priceStarting(request.getPriceStarting())
            .condition(request.getCondition())
            .brand(request.getBrand())
            .sku(request.getSku())
            .stock(request.getStock())
            .seller(seller)
            .isActive(true)
            .build();
        
        Product savedProduct = productRepository.save(product);
        logger.info("Tạo sản phẩm thành công", savedProduct.getId());

        // Xử lý lưu ảnh
        saveProductImages(savedProduct, request.getImages());
        
        return convertToProductResponse(savedProduct);
    }
    
    /**
     * Cập nhật sản phẩm
     */
    @Transactional
    public ProductResponse updateProduct(Integer productId, UpdateProductRequest request, Integer sellerId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy sản phẩm", "Product"));

        if (!product.getSeller().getId().equals(sellerId)) {
            throw new ForbiddenException("Bạn không có quyền chỉnh sửa sản phẩm này", "Product");
        }

        if (request.getName() != null) product.setName(request.getName());
        if (request.getDescription() != null) product.setDescription(request.getDescription());
        if (request.getPriceStarting() != null) product.setPriceStarting(request.getPriceStarting());
        if (request.getCondition() != null) product.setCondition(request.getCondition());
        if (request.getBrand() != null) product.setBrand(request.getBrand());
        if (request.getSku() != null) product.setSku(request.getSku());
        if (request.getStock() != null) product.setStock(request.getStock());
        if (request.getIsActive() != null) product.setIsActive(request.getIsActive());

        if (request.getCategoryId() != null) {
            Category category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy danh mục", "Category"));
            product.setCategory(category);
        }

        Product updatedProduct = productRepository.save(product);
        logger.info("Cập nhật sản phẩm thành công", updatedProduct.getId());

        // Xử lý cập nhật ảnh
        if (request.getKeepImageIds() != null || request.getNewImages() != null) {
            updateProductImages(updatedProduct, request.getKeepImageIds(), request.getNewImages());
        }

        return convertToProductResponse(updatedProduct);
    }

    /**
     * Lấy sản phẩm theo ID
     */
    @Transactional(readOnly = true)
    public ProductResponse getProductById(Integer productId) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy sản phẩm", "Product"));
        return convertToProductResponse(product);
    }
    
    /**
     * Lấy danh sách sản phẩm đang hoạt động
     */
    @Transactional(readOnly = true)
    public List<ProductResponse> getActiveProducts() {
        return productRepository.findByIsActiveTrue()
            .stream()
            .map(this::convertToProductResponse)
            .toList();
    }
    
    /**
     * Lấy danh sách sản phẩm theo category
     */
    @Transactional(readOnly = true)
    public List<ProductResponse> getProductsByCategory(Integer categoryId) {
        return productRepository.findByCategoryId(categoryId)
            .stream()
            .map(this::convertToProductResponse)
            .toList();
    }
    
    /**
     * Xóa sản phẩm
     */
    @Transactional
    public void deleteProduct(Integer productId, Integer userId) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy sản phẩm", "Product"));
        
        // Kiểm tra quyền
        if (!product.getSeller().getId().equals(userId)) {
            throw new ForbiddenException("Bạn không có quyền xóa sản phẩm này", "Product");
        }
        
        // Kiểm tra sản phẩm có trong phiên đấu giá đang hoạt động không
        if (product.getAuctions() != null && product.getAuctions().stream().anyMatch(a -> a.getStatus() == com.example.auctionsystem.entity.Auction.AuctionStatus.ACTIVE)) {
            throw new ConflictException("Không thể xóa sản phẩm đang trong một phiên đấu giá hoạt động.", "Product");
        }

        productRepository.delete(product);
        logger.info("Xóa sản phẩm thành công", productId);
    }
    
    /**
     * Xử lý hậu mãi sau khi thanh toán thành công cho một phiên đấu giá.
     * Giảm số lượng tồn kho của sản phẩm.
     */
    @Transactional
    public void processSale(Integer auctionId) {
        if (auctionId == null) {
            logger.warn("[processSale] Được gọi với auctionId null.");
            return;
        }
        Product product = productRepository.findByAuctionsId(auctionId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy sản phẩm cho phiên đấu giá", "Auction"));

        if (product.getStock() > 0) {
            product.setStock(product.getStock() - 1);
            productRepository.save(product);
            logger.info("[processSale] Đã xử lý tồn kho. Sản phẩm {} hiện còn: {} sản phẩm.", product.getId(), product.getStock());
        } else {
            logger.warn("[processSale] Sản phẩm {} đã hết hàng, không thể trừ tồn kho.", product.getId());
        }
    }

    /**
     * Tìm kiếm sản phẩm
     */
    @Transactional(readOnly = true)
    public List<ProductResponse> searchProducts(String query, Integer categoryId) {
        Specification<Product> spec = (root, criteriaQuery, criteriaBuilder) -> {
            java.util.List<Predicate> predicates = new java.util.ArrayList<>();
            predicates.add(criteriaBuilder.isTrue(root.get("isActive")));

            if (query != null && !query.trim().isEmpty()) {
                predicates.add(criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), "%" + query.toLowerCase() + "%"));
            }
            if (categoryId != null) {
                predicates.add(criteriaBuilder.equal(root.get("category").get("id"), categoryId));
            }
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
        return productRepository.findAll(spec).stream().map(this::convertToProductResponse).toList();
    }

    /**
     * Lấy sản phẩm của một người bán
     */
    @Transactional(readOnly = true)
    public List<ProductResponse> getProductsBySeller(Integer sellerId) {
        return productRepository.findBySellerId(sellerId).stream()
                .map(this::convertToProductResponse)
                .toList();
    }

    /**
     * Lấy sản phẩm của người bán để tạo đấu giá (còn hàng và chưa có đấu giá active)
     */
    @Transactional(readOnly = true)
    public List<ProductResponse> getSellerProductsForAuctionCreation(Integer sellerId) {
        List<Product> products = productRepository.findBySellerIdAndStockGreaterThanAndIsActiveTrue(sellerId, 0);
        return products.stream()
                .filter(p -> p.getAuctions().stream()
                        .noneMatch(a -> a.getStatus() == com.example.auctionsystem.entity.Auction.AuctionStatus.ACTIVE))
                .map(this::convertToProductResponse)
                .toList();
    }

    /**
     * Lưu danh sách ảnh cho sản phẩm
     */
    private void saveProductImages(Product product, List<String> base64Images) {
        if (base64Images == null || base64Images.isEmpty()) {
            return;
        }

        List<ProductImage> imagesToSave = new ArrayList<>();
        for (int i = 0; i < base64Images.size(); i++) {
            String base64Image = base64Images.get(i);
            byte[] imageBytes;
            String mimeType;

            // Kiểm tra xem ảnh là URL mạng (từ tab Link Online) hay Base64
            if (base64Image.startsWith("http://") || base64Image.startsWith("https://")) {
                imageBytes = base64Image.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                mimeType = "url";
            } else {
                String[] parts = base64Image.split(",");
                if (parts.length != 2) continue;

                imageBytes = fileUploadService.convertFromBase64(parts[1]);
                mimeType = parts[0].substring(parts[0].indexOf(':') + 1, parts[0].indexOf(';'));
            }

            ProductImage productImage = new ProductImage();
            productImage.setProduct(product);
            productImage.setImage(imageBytes);
            productImage.setImageMimeType(mimeType);
            productImage.setDisplayOrder(i);
            productImage.setIsPrimary(i == 0);
            imagesToSave.add(productImage);
        }
        productImageRepository.saveAll(imagesToSave);
        logger.info("Đã lưu {} ảnh cho sản phẩm {}", imagesToSave.size(), product.getId());
    }

    /**
     * Cập nhật danh sách ảnh (xóa ảnh cũ, thêm ảnh mới)
     */
    private void updateProductImages(Product product, List<Integer> keepImageIds, List<String> newBase64Images) {
        // 1. Xóa những ảnh không còn được giữ lại
        List<ProductImage> currentImages = productImageRepository.findByProductId(product.getId());
        List<Integer> currentImageIds = currentImages.stream().map(ProductImage::getId).collect(Collectors.toList());

        List<Integer> idsToDelete = new ArrayList<>();
        for (Integer currentId : currentImageIds) {
            if (keepImageIds == null || !keepImageIds.contains(currentId)) {
                idsToDelete.add(currentId);
            }
        }

        if (!idsToDelete.isEmpty()) {
            productImageRepository.deleteAllById(idsToDelete);
            logger.info("Đã xóa {} ảnh cũ của sản phẩm {}.", idsToDelete.size(), product.getId());
        }

        // 2. Thêm các ảnh mới
        if (newBase64Images != null) {
            saveProductImages(product, newBase64Images);
        }
    }
    /**
     * Chuyển Product entity thành ProductResponse DTO
     */
    private ProductResponse convertToProductResponse(Product product) {
        List<ProductImageResponse> imageResponses = new ArrayList<>();
        if (product.getImages() != null) {
            imageResponses = product.getImages().stream()
                    .map(this::convertImageToResponse)
                    .toList();
        }
        
        // Kiểm tra xem sản phẩm có đang trong phiên đấu giá ACTIVE không
        boolean isInActiveAuction = false;
        if (product.getAuctions() != null) {
            isInActiveAuction = product.getAuctions().stream()
                    .anyMatch(a -> a.getStatus() == com.example.auctionsystem.entity.Auction.AuctionStatus.ACTIVE);
        }

        return ProductResponse.builder()
            .id(product.getId())
            .name(product.getName())
            .description(product.getDescription())
            .categoryId(product.getCategory().getId())
            .categoryName(product.getCategory().getName())
            .priceStarting(product.getPriceStarting())
            .condition(product.getCondition())
            .brand(product.getBrand())
            .sku(product.getSku())
            .stock(product.getStock())
            .isActive(product.getIsActive())
            .sellerId(product.getSeller().getId())
            .sellerName(product.getSeller().getFullName())
            .sellerRating(product.getSeller().getRating())
            .isInActiveAuction(isInActiveAuction)
            .createdAt(product.getCreatedAt())
            .images(imageResponses)
            .build();
    }

    private ProductImageResponse convertImageToResponse(ProductImage image) {
        String url;
        if ("url".equals(image.getImageMimeType())) {
            url = new String(image.getImage(), java.nio.charset.StandardCharsets.UTF_8);
        } else {
            String imageStr = new String(image.getImage(), java.nio.charset.StandardCharsets.UTF_8);
            
            // Dọn dẹp chuỗi đề phòng dính ký tự xuống dòng, khoảng trắng hoặc ngoặc kép trong DB
            imageStr = imageStr.replaceAll("[\\r\\n\\t]", "").trim();
            if (imageStr.startsWith("\"") && imageStr.endsWith("\"")) {
                imageStr = imageStr.substring(1, imageStr.length() - 1);
            }
            
            // Bảo vệ chống mã hóa Base64 kép giống như Avatar
            if (imageStr.startsWith("data:image")) {
                url = imageStr;
            } else {
                String base64Image = Base64.getEncoder().encodeToString(image.getImage());
                url = "data:" + image.getImageMimeType() + ";base64," + base64Image;
            }
        }
        return ProductImageResponse.builder()
                .id(image.getId())
                .url(url)
                .isPrimary(image.getIsPrimary())
                .build();
    }
}
