package com.example.auctionsystem.utils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * Tiện Ích Ngày Giờ (DateTime Utils)
 * 
 * Chức năng: Xử lý ngày giờ
 * - Định dạng ngày giờ
 * - Phân tích chuỗi ngày giờ
 * - Tính toán khoảng thời gian
 * - So sánh ngày giờ
 * 
 * @author System
 * @since 1.0
 */
public class DateTimeUtils {
    
    public static final String DEFAULT_DATETIME_FORMAT = "yyyy-MM-dd HH:mm:ss";
    public static final String DEFAULT_DATE_FORMAT = "yyyy-MM-dd";
    public static final String DEFAULT_TIME_FORMAT = "HH:mm:ss";
    
    private static final DateTimeFormatter DATETIME_FORMATTER = 
        DateTimeFormatter.ofPattern(DEFAULT_DATETIME_FORMAT);
    private static final DateTimeFormatter DATE_FORMATTER = 
        DateTimeFormatter.ofPattern(DEFAULT_DATE_FORMAT);
    private static final DateTimeFormatter TIME_FORMATTER = 
        DateTimeFormatter.ofPattern(DEFAULT_TIME_FORMAT);
    
    /**
     * Định dạng LocalDateTime thành chuỗi
     */
    public static String formatDateTime(LocalDateTime dateTime) {
        return dateTime != null ? dateTime.format(DATETIME_FORMATTER) : "";
    }
    
    /**
     * Định dạng LocalDateTime theo pattern tùy chỉnh
     */
    public static String formatDateTime(LocalDateTime dateTime, String pattern) {
        if (dateTime == null) return "";
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern);
        return dateTime.format(formatter);
    }
    
    /**
     * Phân tích chuỗi thành LocalDateTime
     */
    public static LocalDateTime parseDateTime(String dateTimeString) {
        return LocalDateTime.parse(dateTimeString, DATETIME_FORMATTER);
    }
    
    /**
     * Phân tích chuỗi theo pattern tùy chỉnh
     */
    public static LocalDateTime parseDateTime(String dateTimeString, String pattern) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern);
        return LocalDateTime.parse(dateTimeString, formatter);
    }
    
    /**
     * Tính toán thời gian còn lại (tính bằng giây)
     */
    public static long calculateRemainingSeconds(LocalDateTime endDate) {
        if (endDate == null) return 0;
        LocalDateTime now = LocalDateTime.now();
        if (endDate.isBefore(now)) return 0;
        return ChronoUnit.SECONDS.between(now, endDate);
    }
    
    /**
     * Tính toán thời gian còn lại (tính bằng phút)
     */
    public static long calculateRemainingMinutes(LocalDateTime endDate) {
        if (endDate == null) return 0;
        LocalDateTime now = LocalDateTime.now();
        if (endDate.isBefore(now)) return 0;
        return ChronoUnit.MINUTES.between(now, endDate);
    }
    
    /**
     * Kiểm tra ngày giờ đã quá hạn
     */
    public static boolean isExpired(LocalDateTime dateTime) {
        return dateTime != null && dateTime.isBefore(LocalDateTime.now());
    }
    
    /**
     * Kiểm tra ngày giờ chưa đến
     */
    public static boolean isNotYetStarted(LocalDateTime dateTime) {
        return dateTime != null && dateTime.isAfter(LocalDateTime.now());
    }
    
    /**
     * Lấy ngày hiện tại
     */
    public static LocalDateTime getCurrentDateTime() {
        return LocalDateTime.now();
    }
}
