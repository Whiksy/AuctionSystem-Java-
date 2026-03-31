package com.example.auctionsystem.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.SignatureException;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Nhà Cung Cấp JWT Token
 * 
 * Chức năng: Tạo, xác thực JWT token
 * - Tạo token từ Authentication
 * - Xác thực và lấy thông tin từ token
 * - Xử lý hết hạn token (expiration)
 * 
 * @author System
 * @since 1.0
 */
@Component
@Slf4j
public class JwtTokenProvider {
    
    @Value("${app.jwt.secret}")
    private String jwtSecret;
    
    @Value("${app.jwt.expiration}")
    private long jwtExpirationInMs;
    
    /**
     * Tạo JWT Token từ username
     */
    public String generateToken(String username) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + jwtExpirationInMs);
        
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        
        return Jwts.builder()
            .setSubject(username)
            .setIssuedAt(now)
            .setExpiration(expiryDate)
            .signWith(key, SignatureAlgorithm.HS512)
            .compact();
    }
    
    /**
     * Lấy username từ JWT Token
     */
    public String getUsernameFromToken(String token) {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        return Jwts.parserBuilder()
            .setSigningKey(key)
            .build()
            .parseClaimsJws(token)
            .getBody()
            .getSubject();
    }
    
    /**
     * Xác thực JWT Token
     */
    public boolean validateToken(String token) {
        try {
            SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
            Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token);
            return true;
        } catch (MalformedJwtException e) {
            log.error("Token JWT không hợp lệ", e);
        } catch (ExpiredJwtException e) {
            log.error("Token JWT hết hạn", e);
        } catch (UnsupportedJwtException e) {
            log.error("Token JWT không được hỗ trợ", e);
        } catch (IllegalArgumentException e) {
            log.error("JWT claims string rỗng", e);
        } catch (SignatureException e) {
            log.error("Chứng thực JWT thất bại", e);
        }
        return false;
    }
}
