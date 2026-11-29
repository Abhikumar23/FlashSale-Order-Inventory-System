package com.flashsale.notification.repository;

import com.flashsale.notification.entity.Notification;
import com.flashsale.notification.entity.NotificationStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;

public interface NotificationRepository extends MongoRepository<Notification, String> {

    boolean existsByEventId(String eventId);

    List<Notification> findByOrderNumberOrderByCreatedAtAsc(String orderNumber);

    List<Notification> findTop50ByUserIdOrderByCreatedAtDesc(Long userId);

    List<Notification> findTop50ByStatusAndNextRetryAtBefore(NotificationStatus status, Instant time);
}
