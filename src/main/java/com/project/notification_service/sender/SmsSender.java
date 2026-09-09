package com.project.notification_service.sender;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class SmsSender {

    private static final Logger logger = LoggerFactory.getLogger(SmsSender.class);

    public void sendSms(String phone, String message) {
        // A real SMS provider is not configured in this project. Keep the
        // simulated delivery explicit and avoid logging personal data.
        logger.info("SMS delivery simulated; configure a provider to send real messages");
    }
}
