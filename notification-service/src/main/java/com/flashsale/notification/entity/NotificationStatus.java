package com.flashsale.notification.entity;

public enum NotificationStatus {
    PENDING,   // not delivered yet, will be retried
    SENT,      // delivered
    FAILED     // gave up after max attempts
}
