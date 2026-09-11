package com.project.notification_service.service;

import com.project.notification_service.model.NotificationOutbox;
import com.project.notification_service.model.OutboxStatus;
import com.project.notification_service.repository.NotificationOutboxRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class NotificationOutboxPoller {

    private final NotificationOutboxRepository outboxRepository;
    private final NotificationOutboxProcessor processor;

    @Scheduled(fixedDelayString = "${app.outbox.poll-delay-ms:1000}")
    public void publishPendingEvents() {
        for (NotificationOutbox event : outboxRepository
                .findTop50ByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                        OutboxStatus.PENDING, LocalDateTime.now())) {
            processor.publish(event.getId());
        }
    }
}
