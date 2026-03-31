package com.example.auctionsystem.controller;

import com.example.auctionsystem.entity.ProductImage;
import com.example.auctionsystem.repository.ProductImageRepository;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Base64;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * API Phục Vụ Hình Ảnh Sản Phẩm (Image Controller)
 *
 * Điểm cuối (Endpoints):
 * - GET /api/images/product/{productId} - Lấy hình ảnh sản phẩm theo index
 *
 * @author System
 * @since 1.0
 */
@RestController
@RequestMapping("/api/images")
public class ImageController {

    private final ProductImageRepository productImageRepository;
    private final AppLogger logger = LoggerFactory.getLogger("ImageController");

    public ImageController(ProductImageRepository productImageRepository) {
        this.productImageRepository = productImageRepository;
    }

    /**
     * Lấy hình ảnh sản phẩm theo product ID và index
     * GET /api/images/product/{productId}?index=0
     */
    @GetMapping("/product/{productId}")
    public ResponseEntity<byte[]> getProductImage(
            @PathVariable Integer productId,
            @RequestParam(defaultValue = "0") int index) {

        List<ProductImage> images = productImageRepository.findByProductId(productId);

        if (images.isEmpty() || index < 0 || index >= images.size()) {
            return ResponseEntity.notFound().build();
        }

        ProductImage image = images.get(index);
        byte[] imageData = image.getImage();

        if (imageData == null || imageData.length == 0) {
            return ResponseEntity.notFound().build();
        }

        // Xử lý trường hợp image lưu dạng Base64 string
        String imageStr = new String(imageData);
        if (imageStr.startsWith("data:")) {
            // Loại bỏ prefix "data:image/...;base64,"
            int commaIndex = imageStr.indexOf(",");
            if (commaIndex > 0) {
                String base64Data = imageStr.substring(commaIndex + 1);
                imageData = Base64.getDecoder().decode(base64Data);
            }
        }

        String mimeType = image.getImageMimeType() != null ? image.getImageMimeType() : "image/jpeg";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(mimeType));
        headers.setCacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePublic());

        return new ResponseEntity<>(imageData, headers, HttpStatus.OK);
    }
}
