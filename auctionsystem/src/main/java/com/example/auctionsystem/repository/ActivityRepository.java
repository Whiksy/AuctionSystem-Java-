package com.example.auctionsystem.repository;

import com.example.auctionsystem.entity.Activity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository cho Entity Activity
 */
@Repository
public interface ActivityRepository extends JpaRepository<Activity, Integer> {
    List<Activity> findByUserId(Integer userId);
    List<Activity> findByAction(String action);

    boolean existsByUserIdAndAction(Integer userId, String action);

    boolean existsByActionAndTargetTypeAndTargetId(String action, String targetType, Integer targetId);
}
