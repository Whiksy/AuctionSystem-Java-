package com.example.auctionsystem.controller;

import com.example.auctionsystem.dto.request.MessageRequest;
import com.example.auctionsystem.dto.response.MessageResponse;
import com.example.auctionsystem.service.MessageService;
import com.example.auctionsystem.security.SecurityUtils;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

/**
 * API Điều Khiển Tin Nhắn (Message Controller)
 * 
 * Điểm cuối (Endpoints):
 * - POST /api/messages - Gửi tin nhắn
 * - GET /api/messages - Lấy danh sách tin nhắn
 * - GET /api/messages/unread - Lấy tin nhắn chưa đọc
 * - PUT /api/messages/{id}/read - Đánh dấu đã đọc
 * 
 * @author System
 * @since 1.0
 */
@RestController
@RequestMapping("/api/messages")
@Slf4j
public class MessageController {
    
    private final MessageService messageService;
    private final SecurityUtils securityUtils;
    private final AppLogger logger = LoggerFactory.getLogger("MessageController");
    
    public MessageController(MessageService messageService, SecurityUtils securityUtils) {
        this.messageService = messageService;
        this.securityUtils = securityUtils;
    }
    
    /**
     * Gửi tin nhắn
     * POST /api/messages
     */
    @PostMapping
    public ResponseEntity<MessageResponse> sendMessage(@Valid @RequestBody MessageRequest request) {
        Integer senderId = securityUtils.getCurrentUserId();
        
        logger.info("Gửi tin nhắn mới");
        MessageResponse message = messageService.sendMessage(request, senderId);
        return ResponseEntity.status(HttpStatus.CREATED).body(message);
    }
    
    /**
     * Lấy tin nhắn của người dùng
     * GET /api/messages
     */
    @GetMapping
    public ResponseEntity<List<MessageResponse>> getMessages() {
        Integer receiverId = securityUtils.getCurrentUserId();
        
        logger.info("Lấy danh sách tin nhắn");
        List<MessageResponse> messages = messageService.getMessagesByReceiver(receiverId);
        return ResponseEntity.ok(messages);
    }
    
    /**
     * Lấy tin nhắn chưa đọc
     * GET /api/messages/unread
     */
    @GetMapping("/unread")
    public ResponseEntity<List<MessageResponse>> getUnreadMessages() {
        Integer receiverId = securityUtils.getCurrentUserId();
        
        logger.info("Lấy tin nhắn chưa đọc");
        List<MessageResponse> messages = messageService.getUnreadMessages(receiverId);
        return ResponseEntity.ok(messages);
    }
    
    /**
     * Đánh dấu tin nhắn đã đọc
     * PUT /api/messages/{id}/read
     */
    @PutMapping("/{id}/read")
    public ResponseEntity<Void> markMessageAsRead(@PathVariable Integer id) {
        logger.info("Đánh dấu tin nhắn đã đọc", id);
        messageService.markMessageAsRead(id);
        return ResponseEntity.noContent().build();
    }
}
