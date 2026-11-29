package com.flashsale.order.config;

import com.flashsale.events.Topics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfig {

    private static final int PARTITIONS = 3;

    // Topics are created automatically at startup (if they do not exist).
    @Bean
    public NewTopic orderCreatedTopic() {
        return TopicBuilder.name(Topics.ORDER_CREATED).partitions(PARTITIONS).replicas(1).build();
    }

    @Bean
    public NewTopic paymentRequestedTopic() {
        return TopicBuilder.name(Topics.PAYMENT_REQUESTED).partitions(PARTITIONS).replicas(1).build();
    }

    @Bean
    public NewTopic paymentResultTopic() {
        return TopicBuilder.name(Topics.PAYMENT_RESULT).partitions(PARTITIONS).replicas(1).build();
    }

    @Bean
    public NewTopic orderCancelledTopic() {
        return TopicBuilder.name(Topics.ORDER_CANCELLED).partitions(PARTITIONS).replicas(1).build();
    }

    // Dead letter topics: messages that keep failing end up here, so nothing is lost silently.
    @Bean
    public NewTopic paymentResultDlt() {
        return TopicBuilder.name(Topics.PAYMENT_RESULT + ".DLT").partitions(PARTITIONS).replicas(1).build();
    }

    @Bean
    public NewTopic paymentRequestedDlt() {
        return TopicBuilder.name(Topics.PAYMENT_REQUESTED + ".DLT").partitions(PARTITIONS).replicas(1).build();
    }

    @Bean
    public NewTopic orderCreatedDlt() {
        return TopicBuilder.name(Topics.ORDER_CREATED + ".DLT").partitions(PARTITIONS).replicas(1).build();
    }

    @Bean
    public NewTopic orderCancelledDlt() {
        return TopicBuilder.name(Topics.ORDER_CANCELLED + ".DLT").partitions(PARTITIONS).replicas(1).build();
    }

    /**
     * If a consumer fails, retry 3 more times (1 second apart).
     * If it still fails, send the message to "<topic>.DLT" and move on.
     */
    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafkaTemplate) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate);
        return new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 3));
    }
}
