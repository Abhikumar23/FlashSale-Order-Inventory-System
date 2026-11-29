package com.flashsale.notification.service;

import com.flashsale.notification.entity.Notification;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Random;

@Slf4j
@Component
public class NotificationSender {

    private final double failureRate;
    private final Random random = new Random();

    public NotificationSender(@Value("${notification.delivery.failure-rate:0.1}") double failureRate) {
        this.failureRate = failureRate;
    }

    public void send(Notification notification) {
        if (random.nextDouble() < failureRate) {
            throw new IllegalStateException("Email provider is not reachable");
        }
        log.info("NOTIFICATION SENT to user '{}' [{}]: {}",
                notification.getUsername(), notification.getType(), notification.getMessage());
    }
}
