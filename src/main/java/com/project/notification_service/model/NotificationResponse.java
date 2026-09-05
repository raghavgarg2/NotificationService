package com.project.notification_service.model;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class NotificationResponse implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
    private String userId;
    private NotificationChannel channel;
    private String email;
    private String message;
    private NotificationStatus status;
    private String phone;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static NotificationResponse from(Notification notification) {
        NotificationResponse response = new NotificationResponse();
        response.setId(notification.getId());
        response.setUserId(notification.getUserId());
        response.setChannel(notification.getChannel());
        response.setEmail(notification.getEmail());
        response.setMessage(notification.getMessage());
        response.setStatus(notification.getStatus());
        response.setPhone(notification.getPhone());
        response.setCreatedAt(notification.getCreatedAt());
        response.setUpdatedAt(notification.getUpdatedAt());
        return response;
    }
}
