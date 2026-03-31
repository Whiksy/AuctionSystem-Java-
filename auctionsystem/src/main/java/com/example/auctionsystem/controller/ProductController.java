package com.example.auctionsystem.controller;

import com.example.auctionsystem.dto.request.UpdateProductRequest;
import com.example.auctionsystem.dto.request.CreateProductRequest;
import com.example.auctionsystem.dto.response.ProductResponse;
import com.example.auctionsystem.service.ProductService;
import com.example.auctionsystem.security.SecurityUtils;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

/**
 * API Điều Khiển Sản Phẩm (Product Controller)
 * 
 * Điểm cuối (Endpoints):
 * - GET /api/products - Lấy danh sách sản phẩm (chưa dùng, có thể dùng cho trang khám phá)
 * - GET /api/products/{id} - Lấy thông tin sản phẩm
 * - PUT /api/products/{id} - Cập nhật sản phẩm
 * - POST /api/products - Tạo sản phẩm mới
 * - DELETE /api/products/{id} - Xóa sản phẩm
 * - GET /api/products/category/{categoryId} - Lấy sản phẩm theo danh mục
 * - GET /api/products/search - Tìm kiếm sản phẩm
 * - GET /api/products/seller/{sellerId} - Lấy sản phẩm của một người bán
 * - GET /api/products/seller/for-auction - Lấy sản phẩm của người bán đang đăng nhập để tạo đấu giá
 *
 * @author System
 * @since 1.0
 */
@RestController
@RequestMapping("/api/products")
@Slf4j
public class ProductController {
    
    private final ProductService productService;
    private final SecurityUtils securityUtils;
    private final AppLogger logger = LoggerFactory.getLogger("ProductController");
    
    public ProductController(ProductService productService, SecurityUtils securityUtils) {
        this.productService = productService;
        this.securityUtils = securityUtils;
    }
    
    /**
     * Lấy danh sách sản phẩm đang hoạt động
     * GET /api/products
     */
    @GetMapping
    public ResponseEntity<List<ProductResponse>> getAllActiveProducts() {
        logger.info("Lấy danh sách sản phẩm");
        List<ProductResponse> products = productService.getActiveProducts();
        return ResponseEntity.ok(products);
    }
    
    /**
     * Lấy thông tin sản phẩm theo ID
     * GET /api/products/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProductById(@PathVariable Integer id) {
        logger.info("Lấy thông tin sản phẩm", id);
        ProductResponse product = productService.getProductById(id);
        return ResponseEntity.ok(product);
    }
    
    /**
     * Tạo sản phẩm mới
     * POST /api/products
     */
    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody CreateProductRequest request) {
        logger.info("Tạo sản phẩm mới");
        
        Integer userId = securityUtils.getCurrentUserId();
        
        ProductResponse product = productService.createProduct(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(product);
    }
    
    /**
     * Cập nhật sản phẩm
     * PUT /api/products/{id}
     */
    @PutMapping("/{id}")
    public ResponseEntity<ProductResponse> updateProduct(@PathVariable Integer id,
                                                         @Valid @RequestBody UpdateProductRequest request) {
        Integer userId = securityUtils.getCurrentUserId();
        logger.info("Cập nhật sản phẩm", id);
        ProductResponse product = productService.updateProduct(id, request, userId);
        return ResponseEntity.ok(product);
    }

    /**
     * Xóa sản phẩm
     * DELETE /api/products/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Integer id) {
        Integer userId = securityUtils.getCurrentUserId();
        
        logger.info("Xóa sản phẩm", id);
        productService.deleteProduct(id, userId);
        return ResponseEntity.noContent().build();
    }
    
    /**
     * Lấy sản phẩm theo danh mục
     * GET /api/products/category/{categoryId}
     */
    @GetMapping("/category/{categoryId}")
    public ResponseEntity<List<ProductResponse>> getProductsByCategory(@PathVariable Integer categoryId) {
        logger.info("Lấy sản phẩm theo danh mục", categoryId);
        List<ProductResponse> products = productService.getProductsByCategory(categoryId);
        return ResponseEntity.ok(products);
    }

    /**
     * Tìm kiếm sản phẩm
     * GET /api/products/search?q=...&categoryId=...
     */
    @GetMapping("/search")
    public ResponseEntity<List<ProductResponse>> searchProducts(
            @RequestParam(required = false, name = "q") String query,
            @RequestParam(required = false) Integer categoryId) {
        logger.info("Tìm kiếm sản phẩm với các tiêu chí");
        List<ProductResponse> products = productService.searchProducts(query, categoryId);
        return ResponseEntity.ok(products);
    }

    /**
     * Lấy sản phẩm của một người bán
     * GET /api/products/seller/{sellerId}
     */
    @GetMapping("/seller/{sellerId}")
    public ResponseEntity<List<ProductResponse>> getProductsBySeller(@PathVariable Integer sellerId) {
        logger.info("Lấy sản phẩm của người bán", sellerId);
        List<ProductResponse> products = productService.getProductsBySeller(sellerId);
        return ResponseEntity.ok(products);
    }

    @GetMapping("/seller/for-auction")
    public ResponseEntity<List<ProductResponse>> getProductsForAuctionCreation() {
        Integer sellerId = securityUtils.getCurrentUserId();
        logger.info("Lấy sản phẩm của người bán để tạo đấu giá", sellerId);
        List<ProductResponse> products = productService.getSellerProductsForAuctionCreation(sellerId);
        return ResponseEntity.ok(products);
    }
}
