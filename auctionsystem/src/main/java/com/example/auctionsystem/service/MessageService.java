package com.example.auctionsystem.service;

import com.example.auctionsystem.dto.request.MessageRequest;
import com.example.auctionsystem.dto.response.MessageResponse;
import com.example.auctionsystem.entity.Message;
import com.example.auctionsystem.entity.User;
import com.example.auctionsystem.exception.NotFoundException;
import com.example.auctionsystem.exception.ValidationException;
import com.example.auctionsystem.repository.MessageRepository;
import com.example.auctionsystem.repository.UserRepository;
import com.example.auctionsystem.logger.LoggerFactory;
import com.example.auctionsystem.logger.LoggerFactory.AppLogger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Dịch Vụ Tin Nhắn (Message Service)
 * 
 * Chức năng: Quản lý tin nhắn giữa người dùng
 * - Gửi tin nhắn
 * - Lấy tin nhắn
 * - Đánh dấu đã đọc
 * - Xóa tin nhắn
 * 
 * @author System
 * @since 1.0
 */
@Service
@Slf4j
public class MessageService {
    
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final AppLogger logger = LoggerFactory.getLogger("MessageService");
    
    public MessageService(MessageRepository messageRepository, UserRepository userRepository) {
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
    }
    
    /**
     * Gửi tin nhắn
     */
    @Transactional
    public MessageResponse sendMessage(MessageRequest request, Integer senderId) {
        logger.info("Gửi tin nhắn mới", senderId);
        
        // Kiểm tra người gửi
        User sender = userRepository.findById(senderId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy người gửi", "User"));
        
        // Kiểm tra người nhận
        User receiver = userRepository.findById(request.getReceiverId())
            .orElseThrow(() -> new NotFoundException("Không tìm thấy người nhận", "User"));
        
        // Kiểm tra không thể gửi cho chính mình
        if (senderId.equals(request.getReceiverId())) {
            throw new ValidationException("Bạn không thể gửi tin nhắn cho chính mình", "Message");
        }
        
        // Tạo tin nhắn mới
        Message message = Message.builder()
            .sender(sender)
            .receiver(receiver)
            .content(request.getContent())
            .isRead(false)
            .build();
        
        Message savedMessage = messageRepository.save(message);
        logger.info("Gửi tin nhắn thành công", savedMessage.getId());
        
        return convertToMessageResponse(savedMessage);
    }
    
    /**
     * Lấy danh sách tin nhắn của người dùng
     */
    @Transactional(readOnly = true)
    public List<MessageResponse> getMessagesByReceiver(Integer receiverId) {
        return messageRepository.findByReceiverId(receiverId)
            .stream()
            .map(this::convertToMessageResponse)
            .toList();
    }
    
    /**
     * Lấy danh sách tin nhắn chưa đọc
     */
    @Transactional(readOnly = true)
    public List<MessageResponse> getUnreadMessages(Integer receiverId) {
        return messageRepository.findByReceiverIdAndIsReadFalse(receiverId)
            .stream()
            .map(this::convertToMessageResponse)
            .toList();
    }
    
    /**
     * Đánh dấu tin nhắn là đã đọc
     */
    @Transactional
    public void markMessageAsRead(Integer messageId) {
        Message message = messageRepository.findById(messageId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy tin nhắn", "Message"));
        
        message.setIsRead(true);
        messageRepository.save(message);
        logger.info("Đánh dấu tin nhắn đã đọc", messageId);
    }
    
    /**
     * Chuyển Message entity thành MessageResponse DTO
     */
    private MessageResponse convertToMessageResponse(Message message) {
        return MessageResponse.builder()
            .id(message.getId())
            .senderId(message.getSender().getId())
            .senderName(message.getSender().getFullName())
            .receiverId(message.getReceiver().getId())
            .receiverName(message.getReceiver().getFullName())
            .content(message.getContent())
            .isRead(message.getIsRead())
            .createdAt(message.getCreatedAt())
            .build();
    }
}
