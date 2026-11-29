package com.flashsale.notification.service;

import com.flashsale.notification.entity.NotificationType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;


@Slf4j
@Component
public class MessageComposer {

    private final ChatClient chatClient;
    private final boolean aiEnabled;

    public MessageComposer(ChatClient.Builder chatClientBuilder,
                           @Value("${notification.ai.enabled:false}") boolean aiEnabled) {
        this.chatClient = chatClientBuilder
                .defaultSystem("You write short, polite notification messages for an online flash-sale shop. "
                        + "Use at most two sentences. Do not invent facts. Use only the details you are given.")
                .build();
        this.aiEnabled = aiEnabled;
    }

    public String compose(NotificationType type, String details) {
        String fallback = template(type, details);
        if (!aiEnabled) {
            return fallback;
        }
        try {
            String text = chatClient.prompt()
                    .user("Notification type: " + type + "\nDetails: " + details
                            + "\nWrite the message to the customer.")
                    .call()
                    .content();
            return (text == null || text.isBlank()) ? fallback : text.trim();
        } catch (Exception e) {
            log.warn("AI message generation failed, using template instead: {}", e.getMessage());
            return fallback;
        }
    }

    private String template(NotificationType type, String details) {
        return switch (type) {
            case ORDER_PLACED -> "Your order is placed! " + details;
            case PAYMENT_SUCCESS -> "Payment received. " + details;
            case PAYMENT_FAILED -> "Your payment failed. " + details;
            case ORDER_CANCELLED -> "Your order was cancelled. " + details;
        };
    }
}
