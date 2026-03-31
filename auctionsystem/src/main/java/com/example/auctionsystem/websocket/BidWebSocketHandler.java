package com.example.auctionsystem.websocket;

import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

import java.util.HashMap;
import java.util.Map;

/**
 * Xử Lý WebSocket Đấu Giá (Bid WebSocket Handler)
 * 
 * Chức năng: Xử lý tin nhắn WebSocket bids
 * - Nhận lượt nấu giá mới
 * - Phát sóng đến các client
 * - Cập nhật giá hiện tại
 * 
 * Điểm cuối (Endpoints):
 * - /app/bid - Gửi lượt nấu giá mới
 * - /topic/bids - Nhận cập nhật lượt nấu giá
 * 
 * @author System
 * @since 1.0
 */
@Controller
@Slf4j
public class BidWebSocketHandler {
    
    private final AppLogger logger = LoggerFactory.getLogger("BidWebSocketHandler");
    
    /**
     * Nhận lượt nấu giá từ client
     * Gửi vào: /app/bid
     */
    @MessageMapping("/bid")
    @SendTo("/topic/bids")
    public Map<String, Object> handleBid(Map<String, Object> bidMessage) {
        logger.info("Nhận lượt nấu giá từ WebSocket");
        
        // Xử lý lượt nấu giá
        Map<String, Object> response = new HashMap<>();
        response.put("auctionId", bidMessage.get("auctionId"));
        response.put("bidderId", bidMessage.get("bidderId"));
        response.put("amount", bidMessage.get("amount"));
        response.put("timestamp", System.currentTimeMillis());
        response.put("status", "success");
        
        logger.info("Phát sóng lượt nấu giá", bidMessage.get("auctionId"));
        
        return response;
    }
}
