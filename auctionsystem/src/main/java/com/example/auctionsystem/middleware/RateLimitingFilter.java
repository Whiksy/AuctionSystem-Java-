package com.example.auctionsystem.middleware;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rate Limiting Filter
 *
 * Giới hạn số request theo IP để chống lạm dụng:
 * - Auth endpoints (/api/auth/**): 10 requests / 15 phút
 * - Bid endpoints (/api/bids/**): 30 requests / 1 phút
 * - Tất cả API khác: 500 requests / 15 phút
 */
@Component
@Order(1)
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final long WINDOW_AUTH_MS = 15 * 60 * 1000L;  // 15 phút
    private static final int  LIMIT_AUTH     = 10;

    private static final long WINDOW_BID_MS  = 60 * 1000L;        // 1 phút
    private static final int  LIMIT_BID      = 30;

    private static final long WINDOW_API_MS  = 15 * 60 * 1000L;  // 15 phút
    private static final int  LIMIT_API      = 500;

    // key = "TYPE:IP", value = [count, windowStart]
    private final Map<String, long[]> counters = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String ip   = getClientIp(request);
        String path = request.getRequestURI();

        String type;
        int    limit;
        long   windowMs;

        if (path.startsWith("/api/auth/")) {
            type     = "AUTH";
            limit    = LIMIT_AUTH;
            windowMs = WINDOW_AUTH_MS;
        } else if (path.startsWith("/api/bids/")) {
            type     = "BID";
            limit    = LIMIT_BID;
            windowMs = WINDOW_BID_MS;
        } else if (path.startsWith("/api/")) {
            type     = "API";
            limit    = LIMIT_API;
            windowMs = WINDOW_API_MS;
        } else {
            filterChain.doFilter(request, response);
            return;
        }

        String key  = type + ":" + ip;
        long   now  = Instant.now().toEpochMilli();
        long[] slot = counters.compute(key, (k, v) -> {
            if (v == null || now - v[1] > windowMs) {
                return new long[]{1, now};
            }
            v[0]++;
            return v;
        });

        if (slot[0] > limit) {
            response.setContentType("application/json;charset=UTF-8");
            response.setStatus(429);
            response.getWriter().write(
                "{\"error\":\"TOO_MANY_REQUESTS\",\"message\":\"Quá nhiều yêu cầu, vui lòng thử lại sau.\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String getClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
