package com.example.auctionsystem.controller;

import com.example.auctionsystem.entity.ProductImage;
import com.example.auctionsystem.entity.User;
import com.example.auctionsystem.repository.UserRepository;
import com.example.auctionsystem.repository.ProductImageRepository;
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
    private final UserRepository userRepository; // Thêm UserRepository

    public ImageController(ProductImageRepository productImageRepository, UserRepository userRepository) {
        this.productImageRepository = productImageRepository;
        this.userRepository = userRepository;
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

        // Nếu là URL mạng, chuyển hướng trình duyệt tới URL đó
        if ("url".equals(image.getImageMimeType())) {
            String url = new String(imageData, java.nio.charset.StandardCharsets.UTF_8);
            return ResponseEntity.status(HttpStatus.FOUND)
                    .header(HttpHeaders.LOCATION, url)
                    .build();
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

    /**
     * Lấy avatar của người dùng
     * GET /api/images/user/{userId}/avatar
     */
    @GetMapping("/user/{userId}/avatar")
    public ResponseEntity<byte[]> getUserAvatar(@PathVariable Integer userId) {
        User user = userRepository.findById(userId).orElse(null);

        if (user == null || user.getAvatar() == null || user.getAvatar().length == 0) {
            // Có thể trả về một ảnh mặc định hoặc 404
            return ResponseEntity.notFound().build();
        }

        byte[] avatarData = user.getAvatar();

        // Giả định avatar được lưu dưới dạng ảnh jpeg.
        // Để tốt hơn, nên có một trường `avatar_mime_type` trong DB.
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.IMAGE_JPEG);
        headers.setCacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePublic());

        return new ResponseEntity<>(avatarData, headers, HttpStatus.OK);
    }
}
