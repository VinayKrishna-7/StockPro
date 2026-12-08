package com.stockpro.repository;

import com.stockpro.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findTop50ByOrderByCreatedAtDesc();
    List<Notification> findByRecipientIdOrderByCreatedAtDesc(Long recipientId);
    long countByReadFalse();
}
