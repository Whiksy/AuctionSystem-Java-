package com.example.auctionsystem.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import java.util.Arrays;
import com.example.auctionsystem.middleware.JwtAuthenticationFilter;
import com.example.auctionsystem.service.CustomUserDetailsService;
import com.example.auctionsystem.service.OAuth2LoginService;
import com.example.auctionsystem.security.OAuth2AuthenticationSuccessHandler;

/**
 * Cấu Hình Spring Security
 * 
 * Chức năng: Cấu hình xác thực và phân quyền cho API
 * - JWT Token Authentication
 * - OAuth2 (Google, Facebook) - optional
 * - CSRF protection
 * - CORS configuration
 * - Method-level security (@PreAuthorize, @Secured)
 * 
 * @author System
 * @since 1.0
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(
    securedEnabled = true,
    jsr250Enabled = true,
    prePostEnabled = true
)
public class SecurityConfig {
    
    private final CustomUserDetailsService customUserDetailsService;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final OAuth2LoginService oAuth2LoginService;
    private final OAuth2AuthenticationSuccessHandler oAuth2AuthenticationSuccessHandler;
    
    public SecurityConfig(CustomUserDetailsService customUserDetailsService,
                         JwtAuthenticationFilter jwtAuthenticationFilter,
                         OAuth2LoginService oAuth2LoginService,
                         OAuth2AuthenticationSuccessHandler oAuth2AuthenticationSuccessHandler) {
        this.customUserDetailsService = customUserDetailsService;
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.oAuth2LoginService = oAuth2LoginService;
        this.oAuth2AuthenticationSuccessHandler = oAuth2AuthenticationSuccessHandler;
    }
    
    /**
     * Cấu hình Password Encoder sử dụng BCrypt
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
    
    /**
     * Cấu hình Authentication Manager
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }
    
    /**
     * Cấu hình DAO Authentication Provider
     */
    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(customUserDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }
    
    /**
     * Cấu hình CORS để cho phép Frontend (React/Vue ở cổng 3000) gọi API
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(Arrays.asList("*"));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        configuration.setAllowedHeaders(Arrays.asList("*"));
        configuration.setAllowCredentials(true); // Cho phép gửi Cookie/Token
        configuration.setMaxAge(3600L); // Cache pre-flight request trong 1 giờ
        
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration); // Áp dụng cho toàn bộ API
        return source;
    }

    /**
     * Cấu hình Security Filter Chain
     * - Vô hiệu hóa CSRF (vì dùng JWT)
     * - Kích hoạt CORS
     * - Thiết lập Session STATELESS
     * - Cấu hình endpoint permissions
     * - Thêm JWT Authentication Filter
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            
            // KÍCH HOẠT OAUTH2 (GOOGLE LOGIN)
            .oauth2Login(oauth2 -> oauth2
                .userInfoEndpoint(userInfo -> userInfo
                    .userService(oAuth2LoginService)
                )
                .successHandler(oAuth2AuthenticationSuccessHandler)
            )
            
            .authorizeHttpRequests(authz -> authz
                // Public endpoints - không cần authentication
                .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                // MỞ QUYỀN PUBLIC CHO LUỒNG OTP VÀ RESET MẬT KHẨU
                .requestMatchers(HttpMethod.POST, "/api/auth/verify-registration", "/api/auth/resend-otp").permitAll()
                .requestMatchers(HttpMethod.GET,
                        "/api/auth/google", // Cho phép truy cập link đăng nhập Google
                        "/api/categories", "/api/categories/**",
                        "/api/products", "/api/products/search", "/api/products/category/**", "/api/products/seller/**",
                        "/api/auctions", "/api/auctions/search", "/api/auctions/ended", "/api/auctions/seller/**", "/api/auctions/{id}",
                        "/api/bids/auction/**",
                        "/api/images/**"
                ).permitAll()
                .requestMatchers("/api/auth/forgot-password", "/api/auth/reset-password").permitAll()
                .requestMatchers("/ws/**", "/socket.io/**").permitAll()
                .requestMatchers("/error").permitAll() // Sửa lỗi 404 bị Spring biến thành 401 Unauthorized
                // CHUẨN KIẾN TRÚC SPA: Cho phép tải UI Shell (HTML/CSS/JS). Dữ liệu thật được bảo vệ ở phía /api/**
                .requestMatchers("/", "/index", "/index.html", "/admin.html", "/seller.html", "/user.html", "/favicon.ico", "/*.html", "/static/**", "/templates/**", "/css/**", "/js/**", "/images/**").permitAll()
                
                // Seller endpoints
                // BỔ SUNG: Cho phép Seller truy cập vào các API của mình
                .requestMatchers("/api/seller/**").hasAnyRole("SELLER", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/products", "/api/auctions").hasAnyRole("SELLER", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/products/**", "/api/auctions/**").hasAnyRole("SELLER", "ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/products/**", "/api/auctions/**").hasAnyRole("SELLER", "ADMIN")
                
                // Admin endpoints
                .requestMatchers(HttpMethod.GET, "/api/admin/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/admin/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/admin/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/admin/**").hasRole("ADMIN")
                
                // User authenticated endpoints
                .requestMatchers(HttpMethod.GET, "/api/users/**", "/api/auth/me").authenticated()
                .requestMatchers(HttpMethod.PUT, "/api/users/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/bids/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/reviews/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/payments/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/messages/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/messages/**").authenticated()
                
                // Mặc định: cần authentication
                .anyRequest().authenticated()
            )
            .authenticationProvider(authenticationProvider())
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint((request, response, authException) -> {
                    response.setContentType("application/json;charset=UTF-8");
                    response.setStatus(401);
                    response.getWriter().write("{\"error\": \"UNAUTHORIZED\", \"message\": \"Vui lòng đăng nhập để thực hiện chức năng này.\"}");
                })
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    response.setContentType("application/json;charset=UTF-8");
                    response.setStatus(403);
                    response.getWriter().write("{\"error\": \"FORBIDDEN\", \"message\": \"Bạn không có quyền truy cập vào tài nguyên này.\"}");
                })
            );
        
        return http.build();
    }
}
