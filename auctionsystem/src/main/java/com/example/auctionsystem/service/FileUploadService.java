package com.example.auctionsystem.service;

import com.example.auctionsystem.exception.ValidationException;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;

/**
 * Dịch Vụ Tải Lên Tệp (File Upload Service)
 * 
 * Chức náng: Quản lý tải lên tệp
 * - Tải lên hình ảnh
 * - Chuyển đổi thành Base64
 * - Lưu vào cơ sở dữ liệu
 * - Xác thực tệp
 * 
 * @author System
 * @since 1.0
 */
@Service
@Slf4j
public class FileUploadService {
    
    @Value("${file.upload.max-size:5242880}") // 5MB default
    private long maxFileSize;
    
    @Value("${file.upload.directory:/tmp/uploads}")
    private String uploadDirectory;
    
    private final AppLogger logger = LoggerFactory.getLogger("FileUploadService");
    
    private static final String[] ALLOWED_MIME_TYPES = {
        "image/jpeg",
        "image/png",
        "image/gif",
        "image/webp"
    };
    
    /**
     * Tải lên hình ảnh và chuyển đổi thành byte array
     */
    public byte[] uploadImage(MultipartFile file) {
        logger.info("Tải lên hình ảnh", file.getOriginalFilename());
        
        // Kiểm tra file null
        if (file == null || file.isEmpty()) {
            throw new ValidationException("Vui lòng chọn một tệp", "File");
        }
        
        // Kiểm tra kích thước
        if (file.getSize() > maxFileSize) {
            throw new ValidationException("Kích thước tệp vượt quá giới hạn", "File");
        }
        
        // Kiểm tra MIME type
        String mimeType = file.getContentType();
        if (!isAllowedMimeType(mimeType)) {
            throw new ValidationException("Định dạng tệp không được hỗ trợ", "File");
        }
        
        try {
            byte[] fileBytes = file.getBytes();
            logger.info("Tải lên hình ảnh thành công", file.getOriginalFilename());
            return fileBytes;
        } catch (IOException e) {
            logger.error("Lỗi tải lên tệp", e);
            throw new ValidationException("Lỗi tải lên tệp", "File");
        }
    }
    
    /**
     * Chuyển đổi byte array thành Base64
     */
    public String convertToBase64(byte[] imageBytes) {
        if (imageBytes == null || imageBytes.length == 0) {
            return null;
        }
        return Base64.getEncoder().encodeToString(imageBytes);
    }
    
    /**
     * Chuyển đổi Base64 thành byte array
     */
    public byte[] convertFromBase64(String base64String) {
        if (base64String == null || base64String.isEmpty()) {
            return null;
        }
        return Base64.getDecoder().decode(base64String);
    }
    
    /**
     * Lưu tệp vào thư mục
     */
    public String saveFileToDirectory(MultipartFile file, String directoryName) {
        try {
            Path directory = Paths.get(uploadDirectory, directoryName);
            Files.createDirectories(directory);
            
            Path filePath = directory.resolve(file.getOriginalFilename());
            Files.copy(file.getInputStream(), filePath);
            
            logger.info("Lưu tệp vào thư mục thành công", filePath.toString());
            return filePath.toString();
        } catch (IOException e) {
            logger.error("Lỗi lưu tệp", e);
            throw new ValidationException("Lỗi lưu tệp", "File");
        }
    }
    
    /**
     * Kiểm tra MIME type được phép
     */
    private boolean isAllowedMimeType(String mimeType) {
        if (mimeType == null) {
            return false;
        }
        
        for (String allowedType : ALLOWED_MIME_TYPES) {
            if (mimeType.equals(allowedType)) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * Lấy MIME type từ tệp
     */
    public String getMimeType(MultipartFile file) {
        return file.getContentType();
    }
}
