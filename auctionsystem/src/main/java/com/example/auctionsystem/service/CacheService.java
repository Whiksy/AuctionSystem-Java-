package com.example.auctionsystem.service;

import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * Dịch Vụ Bộ Nhớ Đệm (Cache Service)
 * 
 * Chức năng: Quản lý bộ nhớ đệm Redis
 * - Lưu dữ liệu vào cache
 * - Lấy dữ liệu từ cache
 * - Xóa cache
 * - Hết hạn cache
 * 
 * @author System
 * @since 1.0
 */
@Service
@Slf4j
public class CacheService {
    
    private final RedisTemplate<String, Object> redisTemplate;
    private final AppLogger logger = LoggerFactory.getLogger("CacheService");
    
    public CacheService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }
    
    /**
     * Lưu dữ liệu vào cache
     */
    public void set(String key, Object value) {
        try {
            redisTemplate.opsForValue().set(key, value);
            logger.info("Lưu dữ liệu vào cache", key);
        } catch (Exception e) {
            logger.error("Lỗi lưu cache", e);
        }
    }
    
    /**
     * Lưu dữ liệu vào cache với thời gian hết hạn
     */
    public void set(String key, Object value, long timeout, TimeUnit unit) {
        try {
            redisTemplate.opsForValue().set(key, value, timeout, unit);
            logger.info("Lưu dữ liệu vào cache với TTL", key);
        } catch (Exception e) {
            logger.error("Lỗi lưu cache", e);
        }
    }
    
    /**
     * Lấy dữ liệu từ cache
     */
    public Object get(String key) {
        try {
            Object value = redisTemplate.opsForValue().get(key);
            if (value != null) {
                logger.info("Lấy dữ liệu từ cache thành công", key);
            }
            return value;
        } catch (Exception e) {
            logger.error("Lỗi lấy cache", e);
            return null;
        }
    }
    
    /**
     * Xóa cache
     */
    public void delete(String key) {
        try {
            redisTemplate.delete(key);
            logger.info("Xóa cache thành công", key);
        } catch (Exception e) {
            logger.error("Lỗi xóa cache", e);
        }
    }
    
    /**
     * Xóa tất cả cache theo pattern
     */
    public void deleteByPattern(String pattern) {
        try {
            java.util.Set<String> keys = redisTemplate.keys(pattern);
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
                logger.info("Xóa cache theo pattern", pattern + " - " + keys.size() + " keys");
            }
        } catch (Exception e) {
            logger.error("Lỗi xóa cache theo pattern", e);
        }
    }
    
    /**
     * Kiểm tra key có tồn tại
     */
    public boolean hasKey(String key) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(key));
        } catch (Exception e) {
            logger.error("Lỗi kiểm tra key", e);
            return false;
        }
    }
    
    /**
     * Tăng giá trị numeric
     */
    public void increment(String key, long delta) {
        try {
            redisTemplate.opsForValue().increment(key, delta);
            logger.info("Tăng giá trị", key);
        } catch (Exception e) {
            logger.error("Lỗi tăng giá trị", e);
        }
    }
    
    /**
     * Đặt thời gian hết hạn cho key
     */
    public void expire(String key, long timeout, TimeUnit unit) {
        try {
            redisTemplate.expire(key, timeout, unit);
            logger.info("Đặt thời gian hết hạn", key);
        } catch (Exception e) {
            logger.error("Lỗi đặt thời gian hết hạn", e);
        }
    }
}
