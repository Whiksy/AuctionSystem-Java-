package com.example.auctionsystem.repository;

import com.example.auctionsystem.entity.UserRole;
import com.example.auctionsystem.entity.User;
import com.example.auctionsystem.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository Giao Diện cho Quan Hệ Người Dùng-Vai Trò (User Role Repository)
 * 
 * Chức năng: Quản lý quan hệ ManyToMany giữa User và Role
 * 
 * @author System
 * @since 1.0
 */
@Repository
public interface UserRoleRepository extends JpaRepository<UserRole, Integer> {
    
    /**
     * Tìm các vai trò của người dùng
     */
    List<UserRole> findByUserId(Integer userId);
    
    /**
     * Tìm các người dùng có vai trò
     */
    List<UserRole> findByRoleId(Integer roleId);
    
    /**
     * Kiểm tra người dùng có vai trò
     */
    boolean existsByUserIdAndRoleId(Integer userId, Integer roleId);
}
