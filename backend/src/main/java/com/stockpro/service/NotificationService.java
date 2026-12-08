package com.stockpro.service;

import com.stockpro.dto.ReportDtos.AlertEventPayload;
import com.stockpro.dto.ReportDtos.NotificationDto;
import com.stockpro.entity.Notification;
import com.stockpro.entity.User;
import com.stockpro.entity.enums.NotificationType;
import com.stockpro.exception.ResourceNotFoundException;
import com.stockpro.repository.NotificationRepository;
import com.stockpro.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final ObjectProvider<KafkaTemplate<String, Object>> kafkaTemplateProvider;

    @Value("${stockpro.kafka.enabled:false}")
    private boolean kafkaEnabled;

    @Value("${stockpro.kafka.topic-alerts:stockpro.low-stock-alerts}")
    private String alertsTopic;

    @Transactional
    public void sendAlert(NotificationType type, String title, String message, User recipient) {
        if (kafkaEnabled) {
            KafkaTemplate<String, Object> template = kafkaTemplateProvider.getIfAvailable();
            if (template != null) {
                AlertEventPayload payload = AlertEventPayload.builder()
                        .eventType(type.name())
                        .title(title)
                        .message(message)
                        .recipientId(recipient != null ? recipient.getId() : null)
                        .timestamp(LocalDateTime.now())
                        .build();
                try {
                    template.send(alertsTopic, payload);
                    return;
                } catch (Exception ex) {
                    log.warn("Kafka publish failed, persisting notification directly: {}", ex.getMessage());
                }
            }
        }
        persistNotification(type, title, message, recipient);
    }

    @KafkaListener(
            topics = "${stockpro.kafka.topic-alerts:stockpro.low-stock-alerts}",
            groupId = "stockpro-notifications-group",
            autoStartup = "${stockpro.kafka.enabled:false}"
    )
    public void consumeAlertEvent(AlertEventPayload payload) {
        User recipient = payload.getRecipientId() != null
                ? userRepository.findById(payload.getRecipientId()).orElse(null)
                : null;
        persistNotification(NotificationType.valueOf(payload.getEventType()), payload.getTitle(), payload.getMessage(), recipient);
    }

    @Transactional
    public void persistNotification(NotificationType type, String title, String message, User recipient) {
        Notification notification = Notification.builder()
                .type(type)
                .title(title)
                .message(message)
                .recipient(recipient)
                .read(false)
                .build();
        notificationRepository.save(notification);
    }

    public List<NotificationDto> getRecentNotifications() {
        return notificationRepository.findTop50ByOrderByCreatedAtDesc().stream()
                .map(n -> NotificationDto.builder()
                        .id(n.getId())
                        .type(n.getType())
                        .title(n.getTitle())
                        .message(n.getMessage())
                        .read(n.isRead())
                        .createdAt(n.getCreatedAt())
                        .build())
                .toList();
    }

    @Transactional
    public void markAsRead(Long id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + id));
        notification.setRead(true);
        notificationRepository.save(notification);
    }
}
