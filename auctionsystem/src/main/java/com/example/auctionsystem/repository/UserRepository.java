package com.example.auctionsystem.repository;

import com.example.auctionsystem.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository cho Entity User
 * 
 * Chức năng: Truy cập dữ liệu User từ cơ sở dữ liệu
 * - Tìm người dùng theo email
 * - CRUD operations cơ bản
 * 
 * @author System
 * @since 1.0
 */
@Repository
public interface UserRepository extends JpaRepository<User, Integer> {
    
    /**
     * Tìm người dùng theo email
     */
    Optional<User> findByEmail(String email);
    
    /**
     * Tìm người dùng theo Google ID
     */
    Optional<User> findByGoogleId(String googleId);
    
    /**
     * Tìm người dùng theo Facebook ID
     */
    Optional<User> findByFacebookId(String facebookId);
    
    /**
     * Kiểm tra email đã tồn tại hay chưa
     */
    boolean existsByEmail(String email);
    
    /**
     * Kiểm tra số điện thoại đã tồn tại hay chưa
     */
    boolean existsByPhone(String phone);
    
    /**
     * Tìm tất cả người dùng đang hoạt động
     */
    List<User> findByIsActiveTrue();

    long countByIsActiveTrue();
}
