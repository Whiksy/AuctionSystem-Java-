package com.example.auctionsystem.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductImageResponse {
    private Integer id;
    private String url; // Data URI: "data:image/jpeg;base64,..."
    private Boolean isPrimary;
}