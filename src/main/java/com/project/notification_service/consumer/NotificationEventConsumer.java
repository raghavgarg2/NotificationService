package com.project.notification_service.consumer;

import com.project.notification_service.model.NotificationEvent;
import com.project.notification_service.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationEventConsumer {

    private final NotificationService notificationService;

    @KafkaListener(topics = "${app.kafka.topic}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(NotificationEvent event) {
        notificationService.processDelivery(event.notificationId());
    }
}
