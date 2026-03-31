package com.example.auctionsystem.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class UpdateProductRequest {

    @Size(min = 3, max = 255, message = "Tên sản phẩm phải từ 3-255 ký tự")
    private String name;

    @Size(max = 5000, message = "Mô tả sản phẩm tối đa 5000 ký tự")
    private String description;

    private Integer categoryId;

    @DecimalMin(value = "0.01", message = "Giá phải lớn hơn 0")
    private BigDecimal priceStarting;

    private String condition;
    private String brand;
    private String sku;

    @Min(value = 0, message = "Số lượng tối thiểu là 0")
    private Integer stock;

    private Boolean isActive;

    private List<Integer> keepImageIds;

    private List<String> newImages;
}