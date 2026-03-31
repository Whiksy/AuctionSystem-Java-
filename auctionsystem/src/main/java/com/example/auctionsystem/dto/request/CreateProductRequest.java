package com.example.auctionsystem.dto.request;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * DTO: Yêu Cầu Tạo Sản Phẩm
 * 
 * Chức năng: Nhận dữ liệu từ frontend khi seller tạo sản phẩm mới
 * 
 * @author System
 * @since 1.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateProductRequest {
    
    @NotBlank(message = "Tên sản phẩm không được để trống")
    @Size(min = 3, max = 255, message = "Tên sản phẩm phải từ 3-255 ký tự")
    private String name;
    
    @Size(max = 5000, message = "Mô tả sản phẩm tối đa 5000 ký tự")
    private String description;
    
    @NotNull(message = "Danh mục không được để trống")
    private Integer categoryId;
    
    @NotNull(message = "Giá khởi điểm không được để trống")
    @DecimalMin(value = "0.01", message = "Giá phải lớn hơn 0")
    private BigDecimal priceStarting;
    
    @NotBlank(message = "Tình trạng sản phẩm không được để trống")
    private String condition;
    
    private String brand;
    private String sku;
    
    @Min(value = 1, message = "Số lượng tối thiểu là 1")
    private Integer stock;

    private List<String> images;
}
