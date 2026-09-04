package com.project.notification_service.repository;

import com.project.notification_service.model.Notification;
import com.project.notification_service.model.NotificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByUserIdOrderByCreatedAtDesc(String userId);

    List<Notification> findByStatusOrderByCreatedAtDesc(NotificationStatus status);
}
