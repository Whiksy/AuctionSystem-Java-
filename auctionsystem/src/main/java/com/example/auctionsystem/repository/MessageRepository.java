package com.example.auctionsystem.repository;

import com.example.auctionsystem.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository cho Entity Message
 */
@Repository
public interface MessageRepository extends JpaRepository<Message, Integer> {
    List<Message> findByReceiverId(Integer receiverId);
    List<Message> findBySenderIdAndReceiverId(Integer senderId, Integer receiverId);
    List<Message> findByReceiverIdAndIsReadFalse(Integer receiverId);
}
