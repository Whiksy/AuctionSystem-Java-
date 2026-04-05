package com.example.auctionsystem.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO: Yêu Cầu Đăng Ký
 * 
 * Chức năng: Nhận dữ liệu từ frontend khi người dùng đăng ký tài khoản
 * - Email: địa chỉ email
 * - Password: mật khẩu
 * - Full Name: tên đầy đủ
 * - Role: vai trò (USER, SELLER)
 * 
 * @author System
 * @since 1.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RegisterRequest {
    
    @NotBlank(message = "Email không được để trống")
    @Email(message = "Email không hợp lệ")
    private String email;
    
    @NotBlank(message = "Mật khẩu không được để trống")
    @Size(min = 6, max = 50, message = "Mật khẩu phải từ 6-50 ký tự")
    private String password;
    
    @NotBlank(message = "Tên không được để trống")
    @Size(min = 2, max = 50, message = "Tên phải từ 2-50 ký tự")
    private String fullName;
    
    private String role;

    // Bỏ @NotBlank, cập nhật Regex để cho phép chuỗi rỗng hoặc đúng định dạng SĐT
    @Pattern(regexp = "^$|^(0[3|5|7|8|9])+([0-9]{8})$", message = "Số điện thoại không hợp lệ.")
    private String phone;

    @NotBlank(message = "Địa chỉ không được để trống")
    @Size(max = 500, message = "Địa chỉ không được quá 500 ký tự")
    private String address;

    /**
     * Dùng để nhận chuỗi Base64 từ frontend
     */
    private String avatar;
}
