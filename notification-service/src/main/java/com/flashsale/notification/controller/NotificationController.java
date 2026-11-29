package com.flashsale.notification.controller;

import com.flashsale.notification.entity.Notification;
import com.flashsale.notification.repository.NotificationRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "See the notifications that were sent")
public class NotificationController {

    private final NotificationRepository notificationRepository;

    @GetMapping("/order/{orderNumber}")
    public List<Notification> byOrder(@PathVariable String orderNumber) {
        return notificationRepository.findByOrderNumberOrderByCreatedAtAsc(orderNumber);
    }

    @GetMapping("/user/{userId}")
    public List<Notification> byUser(@PathVariable Long userId) {
        return notificationRepository.findTop50ByUserIdOrderByCreatedAtDesc(userId);
    }
}
