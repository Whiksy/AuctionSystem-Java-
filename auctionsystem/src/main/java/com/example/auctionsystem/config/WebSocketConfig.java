package com.example.auctionsystem.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * Cấu Hình WebSocket
 * 
 * Chức năng: Cấu hình Spring WebSocket để hỗ trợ real-time bidding
 * - Sử dụng STOMP (Simple Text Oriented Messaging Protocol)
 * - Hỗ trợ message broker
 * - Cho phép client subscribe/publish các topics
 * 
 * Các endpoint:
 * - /ws/auction: Kết nối WebSocket
 * - /topic/bids: Nhận cập nhật bid realtime
 * - /topic/auctions: Nhận cập nhật trạng thái auction
 * - /app/bid: Gửi bid
 * 
 * @author System
 * @since 1.0
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {
    
    /**
     * Cấu hình message broker
     * - Cho phép subscribe /topic/* và /queue/*
     * - Application prefix /app
     */
    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        config.enableSimpleBroker("/topic", "/queue");
        config.setApplicationDestinationPrefixes("/app");
        config.setUserDestinationPrefix("/user");
    }
    
    /**
     * Cấu hình STOMP endpoint
     * - /ws/auction: WebSocket endpoint
     * - Hỗ trợ fallback (SockJS)
     * - Cho phép CORS
     */
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws/auction")
            .setAllowedOriginPatterns("*")
            .withSockJS();
    }
}
