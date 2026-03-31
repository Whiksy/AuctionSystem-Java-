package com.example.auctionsystem.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import java.text.SimpleDateFormat;

/**
 * Cấu Hình Jackson ObjectMapper
 * 
 * Chức năng: Cấu hình serialization/deserialization JSON
 * - Hỗ trợ Java 8 Time API (LocalDateTime, LocalDate, etc.)
 * - Custom date format
 * - Pretty print JSON
 * 
 * @author System
 * @since 1.0
 */
@Configuration
public class JacksonConfig {
    
    /**
     * Cấu hình ObjectMapper
     */
    @Bean
    public ObjectMapper objectMapper() {
        return Jackson2ObjectMapperBuilder.json()
            .modules(new JavaTimeModule())
            .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .dateFormat(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss"))
            .build();
    }
}
