package com.project.notification_service.service;

import com.project.notification_service.model.Notification;
import com.project.notification_service.model.NotificationEvent;
import com.project.notification_service.model.NotificationOutbox;
import com.project.notification_service.model.NotificationStatus;
import com.project.notification_service.model.OutboxStatus;
import com.project.notification_service.repository.NotificationOutboxRepository;
import com.project.notification_service.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class NotificationOutboxProcessor {

    private static final Logger logger = LoggerFactory.getLogger(NotificationOutboxProcessor.class);

    private final NotificationOutboxRepository outboxRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationPublisher publisher;
    private final NotificationService notificationService;

    @Value("${app.outbox.max-attempts:5}")
    private int maxAttempts;

    @Transactional
    public void publish(Long outboxId) {
        NotificationOutbox outbox = outboxRepository.findById(outboxId).orElse(null);
        if (outbox == null || outbox.getStatus() != OutboxStatus.PENDING) {
            return;
        }

        try {
            publisher.publish(new NotificationEvent(outbox.getNotificationId()));
            outbox.setStatus(OutboxStatus.PUBLISHED);
            outbox.setPublishedAt(LocalDateTime.now());
            outbox.setLastError(null);
            outboxRepository.save(outbox);
        } catch (RuntimeException exception) {
            outbox.setRetryCount(outbox.getRetryCount() + 1);
            outbox.setLastError(exception.getClass().getSimpleName());

            if (outbox.getRetryCount() >= maxAttempts) {
                outbox.setStatus(OutboxStatus.FAILED);
                notificationRepository.findById(outbox.getNotificationId()).ifPresent(notification -> {
                    notification.setStatus(NotificationStatus.FAILED);
                    notification.setLastError("Kafka publication failed after retries");
                    notificationRepository.save(notification);
                });
                notificationService.evictUserNotificationsCache();
                logger.error("Outbox event {} failed after {} attempts", outboxId, outbox.getRetryCount());
            } else {
                long delaySeconds = 1L << Math.min(outbox.getRetryCount() - 1, 5);
                outbox.setNextAttemptAt(LocalDateTime.now().plusSeconds(delaySeconds));
                logger.warn("Outbox event {} publication failed; retry {} of {}", outboxId,
                        outbox.getRetryCount(), maxAttempts);
            }
            outboxRepository.save(outbox);
        }
    }
}
