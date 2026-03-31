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
 * Xử Lý WebSocket Đấu Giá (Auction WebSocket Handler)
 * 
 * Chức năng: Xử lý tin nhắn WebSocket auction
 * - Phát sóng cập nhật trạng thái đấu giá
 * - Thông báo kết thúc đấu giá
 * - Cập nhật thời gian còn lại
 * 
 * Điểm cuối (Endpoints):
 * - /app/auction - Gửi cập nhật đấu giá
 * - /topic/auctions - Nhận cập nhật đấu giá
 * 
 * @author System
 * @since 1.0
 */
@Controller
@Slf4j
public class AuctionWebSocketHandler {
    
    private final AppLogger logger = LoggerFactory.getLogger("AuctionWebSocketHandler");
    
    /**
     * Nhận cập nhật đấu giá từ client
     * Gửi vào: /app/auction
     */
    @MessageMapping("/auction")
    @SendTo("/topic/auctions")
    public Map<String, Object> handleAuctionUpdate(Map<String, Object> auctionMessage) {
        logger.info("Nhận cập nhật đấu giá từ WebSocket");
        
        // Xử lý cập nhật đấu giá
        Map<String, Object> response = new HashMap<>();
        response.put("auctionId", auctionMessage.get("auctionId"));
        response.put("status", auctionMessage.get("status"));
        response.put("currentPrice", auctionMessage.get("currentPrice"));
        response.put("remainingTime", auctionMessage.get("remainingTime"));
        response.put("timestamp", System.currentTimeMillis());
        
        logger.info("Phát sóng cập nhật đấu giá", auctionMessage.get("auctionId"));
        
        return response;
    }
}
