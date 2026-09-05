package com.project.notification_service.service;

import com.project.notification_service.model.Notification;
import com.project.notification_service.model.NotificationChannel;
import com.project.notification_service.model.NotificationOutbox;
import com.project.notification_service.model.NotificationRequest;
import com.project.notification_service.model.NotificationResponse;
import com.project.notification_service.model.NotificationStatus;
import com.project.notification_service.model.OutboxStatus;
import com.project.notification_service.repository.NotificationOutboxRepository;
import com.project.notification_service.repository.NotificationRepository;
import com.project.notification_service.sender.EmailSender;
import com.project.notification_service.sender.SmsSender;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final Logger logger = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository repository;
    private final NotificationOutboxRepository outboxRepository;
    private final EmailSender emailSender;
    private final SmsSender smsSender;

    @CacheEvict(cacheNames = "userNotifications", allEntries = true)
    @Transactional
    public NotificationResponse send(NotificationRequest request) {
        NotificationChannel channel = parseChannel(request.getChannel());
        validateDestination(request, channel);

        Notification notification = new Notification();
        notification.setUserId(request.getUserId().trim());
        notification.setChannel(channel);
        notification.setEmail(blankToNull(request.getEmail()));
        notification.setPhone(blankToNull(request.getPhone()));
        notification.setMessage(request.getMessage().trim());
        notification.setStatus(NotificationStatus.PENDING);

        Notification saved = repository.save(notification);
        outboxRepository.save(newOutboxEvent(saved.getId()));
        return NotificationResponse.from(saved);
    }

    @CacheEvict(cacheNames = "userNotifications", allEntries = true, beforeInvocation = true)
    public void processDelivery(Long notificationId) {
        Notification notification = repository.findById(notificationId)
                .orElseThrow(() -> new NotificationNotFoundException(notificationId));

        if (notification.getStatus() == NotificationStatus.SENT
                || notification.getStatus() == NotificationStatus.SIMULATED) {
            return;
        }

        notification.setStatus(NotificationStatus.PROCESSING);
        notification.setLastError(null);
        repository.save(notification);

        try {
            if (notification.getChannel() == NotificationChannel.EMAIL) {
                emailSender.sendEmail(notification.getEmail(), "Notification", notification.getMessage());
                notification.setStatus(NotificationStatus.SENT);
            } else {
                smsSender.sendSms(notification.getPhone(), notification.getMessage());
                notification.setStatus(NotificationStatus.SIMULATED);
            }
            repository.save(notification);
        } catch (RuntimeException exception) {
            logger.warn("Delivery failed for notification {} ({})", notificationId,
                    exception.getClass().getSimpleName());
            notification.setStatus(NotificationStatus.FAILED);
            notification.setLastError(errorMessage(exception));
            repository.save(notification);
            throw exception;
        }
    }

    @CacheEvict(cacheNames = "userNotifications", allEntries = true)
    @Transactional
    public NotificationResponse retry(Long id) {
        Notification notification = findNotification(id);
        if (notification.getStatus() != NotificationStatus.FAILED) {
            throw new IllegalArgumentException("Only failed notifications can be retried");
        }

        notification.setStatus(NotificationStatus.PENDING);
        notification.setLastError(null);
        Notification saved = repository.save(notification);
        outboxRepository.save(newOutboxEvent(saved.getId()));
        return NotificationResponse.from(saved);
    }

    public List<NotificationResponse> getAll() {
        return repository.findAll().stream().map(NotificationResponse::from).toList();
    }

    public NotificationResponse getById(Long id) {
        return NotificationResponse.from(findNotification(id));
    }

    @Cacheable(cacheNames = "userNotifications", key = "#userId")
    public List<NotificationResponse> getByUser(String userId) {
        return repository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(NotificationResponse::from).toList();
    }

    public List<NotificationResponse> getByStatus(String status) {
        NotificationStatus parsedStatus;
        try {
            parsedStatus = NotificationStatus.valueOf(status.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Unknown notification status: " + status);
        }
        return repository.findByStatusOrderByCreatedAtDesc(parsedStatus)
                .stream().map(NotificationResponse::from).toList();
    }

    @CacheEvict(cacheNames = "userNotifications", allEntries = true)
    public void evictUserNotificationsCache() {
        // Called when an outbox retry changes a notification's status.
    }

    private Notification findNotification(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotificationNotFoundException(id));
    }

    private NotificationChannel parseChannel(String channel) {
        try {
            return NotificationChannel.valueOf(channel.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Channel must be EMAIL or SMS");
        }
    }

    private void validateDestination(NotificationRequest request, NotificationChannel channel) {
        if (channel == NotificationChannel.EMAIL && blankToNull(request.getEmail()) == null) {
            throw new IllegalArgumentException("Email is required for the EMAIL channel");
        }
        if (channel == NotificationChannel.SMS && blankToNull(request.getPhone()) == null) {
            throw new IllegalArgumentException("Phone is required for the SMS channel");
        }
        if (channel == NotificationChannel.SMS
                && !request.getPhone().trim().matches("\\+?[1-9][0-9]{7,14}")) {
            throw new IllegalArgumentException("Phone must use international format, for example +14155550123");
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private NotificationOutbox newOutboxEvent(Long notificationId) {
        NotificationOutbox event = new NotificationOutbox();
        event.setNotificationId(notificationId);
        event.setStatus(OutboxStatus.PENDING);
        event.setRetryCount(0);
        return event;
    }

    private String errorMessage(RuntimeException exception) {
        return exception.getClass().getSimpleName();
    }
}
