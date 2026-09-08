package com.project.notification_service.service;

import com.project.notification_service.model.NotificationEvent;

public interface NotificationPublisher {

    void publish(NotificationEvent event);
}
