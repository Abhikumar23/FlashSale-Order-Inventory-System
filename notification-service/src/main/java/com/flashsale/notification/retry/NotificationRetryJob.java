package com.flashsale.notification.retry;

import com.flashsale.notification.entity.Notification;
import com.flashsale.notification.entity.NotificationStatus;
import com.flashsale.notification.repository.NotificationRepository;
import com.flashsale.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationRetryJob {

    private final NotificationRepository notificationRepository;
    private final NotificationService notificationService;

    @Scheduled(fixedDelayString = "${notification.retry.interval-ms:15000}", initialDelay = 20000)
    public void retryPending() {
        List<Notification> due = notificationRepository
                .findTop50ByStatusAndNextRetryAtBefore(NotificationStatus.PENDING, Instant.now());
        if (due.isEmpty()) {
            return;
        }
        log.info("Retrying {} pending notification(s)", due.size());
        for (Notification notification : due) {
            try {
                notificationService.retry(notification);
            } catch (Exception e) {
                log.error("Retry failed for notification {}", notification.getId(), e);
            }
        }
    }
}
