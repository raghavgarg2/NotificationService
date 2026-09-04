package com.project.notification_service.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class NotificationRequest {

    @NotBlank(message = "User ID is required")
    @Size(max = 100, message = "User ID must be 100 characters or fewer")
    private String userId;

    @NotBlank(message = "Channel is required")
    private String channel;

    @Email(message = "Email address must be valid")
    @Size(max = 320, message = "Email address must be 320 characters or fewer")
    private String email;

    @Size(max = 30, message = "Phone number must be 30 characters or fewer")
    private String phone;

    @NotBlank(message = "Message is required")
    @Size(max = 20_000, message = "Message must be 20,000 characters or fewer")
    private String message;
}
