package com.example.auctionsystem.utils;

import java.util.regex.Pattern;

/**
 * Tiện Ích Xác Thực (Validation Utils)
 * 
 * Chức năng: Xác thực dữ liệu đầu vào
 * - Xác thực email
 * - Xác thực mật khẩu
 * - Xác thực số điện thoại
 * - Xác thực URL
 * 
 * @author System
 * @since 1.0
 */
public class ValidationUtils {
    
    private static final String EMAIL_PATTERN = 
        "^[A-Za-z0-9+_.-]+@(.+)$";
    
    private static final String PHONE_PATTERN = 
        "^[0-9]{10,11}$";
    
    private static final String URL_PATTERN = 
        "^(https?://)?([\\da-z\\.-]+)\\.([a-z\\.]{2,6})([/\\w \\.-]*)*/?$";
    
    private static final Pattern emailPattern = Pattern.compile(EMAIL_PATTERN);
    private static final Pattern phonePattern = Pattern.compile(PHONE_PATTERN);
    private static final Pattern urlPattern = Pattern.compile(URL_PATTERN);
    
    /**
     * Xác thực email
     */
    public static boolean isValidEmail(String email) {
        return email != null && emailPattern.matcher(email).matches();
    }
    
    /**
     * Xác thực mật khẩu
     * Yêu cầu: ít nhất 6 ký tự
     */
    public static boolean isValidPassword(String password) {
        return password != null && password.length() >= 6;
    }
    
    /**
     * Xác thực số điện thoại
     * Yêu cầu: 10-11 chữ số
     */
    public static boolean isValidPhoneNumber(String phone) {
        return phone != null && phonePattern.matcher(phone).matches();
    }
    
    /**
     * Xác thực URL
     */
    public static boolean isValidUrl(String url) {
        return url != null && urlPattern.matcher(url).matches();
    }
    
    /**
     * Xác thực string không trống
     */
    public static boolean isNotEmpty(String str) {
        return str != null && !str.trim().isEmpty();
    }
    
    /**
     * Xác thực số dương
     */
    public static boolean isPositive(Number number) {
        return number != null && number.doubleValue() > 0;
    }
}
