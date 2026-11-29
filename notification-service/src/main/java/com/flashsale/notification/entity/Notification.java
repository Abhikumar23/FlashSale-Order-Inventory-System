package com.flashsale.notification.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * A notification stored in MongoDB.
 * eventId has a UNIQUE index: one Kafka event can create only one notification (idempotent consumer).
 */
@Document(collection = "notifications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {

    @Id
    private String id;

    @Indexed(unique = true)
    private String eventId;

    @Indexed
    private String orderNumber;

    @Indexed
    private Long userId;

    private String username;
    private NotificationType type;
    private String message;
    private NotificationStatus status;
    private int attempts;
    private String lastError;
    private Instant nextRetryAt;
    private Instant createdAt;
    private Instant sentAt;
}
