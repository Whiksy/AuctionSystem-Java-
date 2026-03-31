package com.example.auctionsystem.utils;

/**
 * Tiện Ích Chuyển Đổi (Conversion Utils)
 * 
 * Chức năng: Chuyển đổi dữ liệu
 * - Chuyển đổi kiểu dữ liệu
 * - Làm sạch dữ liệu
 * - Format dữ liệu
 * 
 * @author System
 * @since 1.0
 */
public class ConversionUtils {
    
    /**
     * Chuyển đổi string thành integer
     */
    public static Integer toInteger(String value) {
        try {
            return value != null && !value.isEmpty() ? Integer.parseInt(value) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
    
    /**
     * Chuyển đổi string thành long
     */
    public static Long toLong(String value) {
        try {
            return value != null && !value.isEmpty() ? Long.parseLong(value) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
    
    /**
     * Chuyển đổi string thành double
     */
    public static Double toDouble(String value) {
        try {
            return value != null && !value.isEmpty() ? Double.parseDouble(value) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
    
    /**
     * Chuyển đổi string thành boolean
     */
    public static Boolean toBoolean(String value) {
        if (value == null || value.isEmpty()) return null;
        return "true".equalsIgnoreCase(value) || "1".equals(value) || "yes".equalsIgnoreCase(value);
    }
    
    /**
     * Làm sạch string (trim và xóa ký tự đặc biệt)
     */
    public static String sanitizeString(String value) {
        if (value == null) return null;
        return value.trim().replaceAll("[<>\"']", "");
    }
    
    /**
     * Lấy tên miền từ email
     */
    public static String getDomainFromEmail(String email) {
        if (email == null || !email.contains("@")) return null;
        return email.substring(email.indexOf("@") + 1);
    }
    
    /**
     * Ẩn email (chỉ hiển thị phần đầu)
     */
    public static String maskEmail(String email) {
        if (email == null || email.isEmpty()) return "";
        String[] parts = email.split("@");
        if (parts.length != 2) return email;
        
        String localPart = parts[0];
        String domain = parts[1];
        
        if (localPart.length() <= 2) {
            return "*@" + domain;
        }
        
        return localPart.substring(0, 2) + "*****@" + domain;
    }
    
    /**
     * Ẩn số điện thoại
     */
    public static String maskPhoneNumber(String phone) {
        if (phone == null || phone.length() < 4) return phone;
        return "****" + phone.substring(phone.length() - 4);
    }
}
