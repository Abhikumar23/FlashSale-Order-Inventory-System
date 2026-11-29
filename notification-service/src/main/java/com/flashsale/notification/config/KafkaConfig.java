package com.flashsale.notification.config;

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

    @Bean
    public NewTopic orderCreatedTopic() {
        return TopicBuilder.name(Topics.ORDER_CREATED).partitions(PARTITIONS).replicas(1).build();
    }

    @Bean
    public NewTopic paymentResultTopic() {
        return TopicBuilder.name(Topics.PAYMENT_RESULT).partitions(PARTITIONS).replicas(1).build();
    }

    @Bean
    public NewTopic orderCancelledTopic() {
        return TopicBuilder.name(Topics.ORDER_CANCELLED).partitions(PARTITIONS).replicas(1).build();
    }

    @Bean
    public NewTopic orderCreatedDlt() {
        return TopicBuilder.name(Topics.ORDER_CREATED + ".DLT").partitions(PARTITIONS).replicas(1).build();
    }

    @Bean
    public NewTopic paymentResultDlt() {
        return TopicBuilder.name(Topics.PAYMENT_RESULT + ".DLT").partitions(PARTITIONS).replicas(1).build();
    }

    @Bean
    public NewTopic orderCancelledDlt() {
        return TopicBuilder.name(Topics.ORDER_CANCELLED + ".DLT").partitions(PARTITIONS).replicas(1).build();
    }

    /** Retry a failing message 3 times (1 second apart), then park it in "<topic>.DLT". */
    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafkaTemplate) {
        return new DefaultErrorHandler(new DeadLetterPublishingRecoverer(kafkaTemplate), new FixedBackOff(1000L, 3));
    }
}
