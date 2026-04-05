package com.example.auctionsystem.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@Slf4j
public class OAuth2AuthenticationSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final JwtTokenProvider tokenProvider;

    // Đọc URL của giao diện người dùng (Mặc định rỗng để dùng đường dẫn tương đối)
    @Value("${app.frontend-url:}")
    private String frontendUrl;

    public OAuth2AuthenticationSuccessHandler(JwtTokenProvider tokenProvider) {
        this.tokenProvider = tokenProvider;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException, ServletException {
        CustomOAuth2User oauthUser = (CustomOAuth2User) authentication.getPrincipal();
        String email = oauthUser.getName(); 

        String token = tokenProvider.generateToken(email);
        
        String targetUrl;
        // Nếu cấu hình đang trỏ nhầm sang cổng 3000 của React/Vue, ta ép nó dùng đường dẫn tương đối (về lại 8080)
        if (frontendUrl == null || frontendUrl.isEmpty() || frontendUrl.contains("localhost:3000")) {
            targetUrl = "/?token=" + token;
        } else {
            targetUrl = frontendUrl + "/?token=" + token;
        }
        
        log.info("Đăng nhập OAuth2 thành công cho {}. Đang chuyển hướng về {}", email, targetUrl);
        getRedirectStrategy().sendRedirect(request, response, targetUrl);
    }
}