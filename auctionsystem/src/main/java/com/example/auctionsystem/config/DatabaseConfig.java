package com.example.auctionsystem.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * Cấu Hình Cơ Sở Dữ Liệu
 * 
 * Chức năng: Cấu hình JPA, Hibernate và hỗ trợ nhữngfeature cứng
 * - Kích hoạt Audit (tự động ghi createdAt, updatedAt)
 * - Kích hoạt Repository scanning
 * - Kích hoạt Transaction Management
 * 
 * @author System
 * @since 1.0
 */
@Configuration
@EnableJpaRepositories(basePackages = "com.example.auctionsystem.repository")
@EnableTransactionManagement
@EnableJpaAuditing
public class DatabaseConfig {
    
    // Các cấu hình mặc định của Spring Data JPA được kế thừa từ Spring Boot
    // - Hibernate tự động tạo/cập nhật schema dựa trên @Entity
    // - Hỗ trợ @Transactional annotations
    // - Tự động inject EntityManager
    
}
