package com.example.auctionsystem.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Cấu Hình CORS (Cross-Origin Resource Sharing)
 * 
 * Chức năng: Cho phép các request từ các domain khác truy cập API
 * - Hỗ trợ frontend từ localhost:3000, 3001, etc.
 * - Cho phép các methods: GET, POST, PUT, DELETE, PATCH
 * - Hỗ trợ credentials (cookies, tokens)
 * 
 * @author System
 * @since 1.0
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {
    
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
            .allowedOriginPatterns("http://localhost:*", "http://127.0.0.1:*")
            .allowedMethods("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS")
            .allowedHeaders("*")
            .allowCredentials(true)
            .maxAge(3600);
        
        // Cho phép WebSocket
        registry.addMapping("/ws/**")
            .allowedOriginPatterns("http://localhost:*", "http://127.0.0.1:*")
            .allowedMethods("GET", "POST")
            .allowedHeaders("*")
            .allowCredentials(true)
            .maxAge(3600);
    }
}
