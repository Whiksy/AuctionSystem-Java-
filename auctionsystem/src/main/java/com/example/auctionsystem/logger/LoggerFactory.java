package com.example.auctionsystem.logger;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Nhà Cung Cấp Logger
 * 
 * Chức năng: Cung cấp Logger instance cho các class
 * - Wrapper cho SLF4J Logback
 * - Cung cấp phương thức tiện lợi để logging
 * 
 * @author System
 * @since 1.0
 */
@Component
@Slf4j
public class LoggerFactory {
    
    /**
     * Lấy Logger instance
     */
    public static AppLogger getLogger(String name) {
        return new AppLogger(name);
    }
    
    /**
     * Lớp AppLogger wrapper
     */
    public static class AppLogger {
        private static final org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger(AppLogger.class);
        private final String name;
        
        public AppLogger(String name) {
            this.name = name;
        }
        
        public void debug(String message) {
            logger.debug("[{}] {}", name, message);
        }
        
        public void debug(String message, Object arg) {
            logger.debug("[{}] {} - {}", name, message, arg);
        }
        
        public void info(String message) {
            logger.info("[{}] {}", name, message);
        }
        
        public void info(String message, Object arg) {
            logger.info("[{}] {} - {}", name, message, arg);
        }
        
        public void info(String message, Object arg1, Object arg2) {
            logger.info("[{}] {} - {} - {}", name, message, arg1, arg2);
        }
        
        public void warn(String message) {
            logger.warn("[{}] {}", name, message);
        }
        
        public void warn(String message, Object arg) {
            logger.warn("[{}] {} - {}", name, message, arg);
        }
        
        public void warn(String message, Exception ex) {
            logger.warn("[{}] {}", name, message, ex);
        }
        
        public void error(String message) {
            logger.error("[{}] {}", name, message);
        }
        
        public void error(String message, Exception ex) {
            logger.error("[{}] {}", name, message, ex);
        }
        
        public void error(String message, Object arg, Exception ex) {
            logger.error("[{}] {} - {}", name, message, arg, ex);
        }
    }
}
