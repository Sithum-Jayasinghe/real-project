package com.smartorder.orderservice.messaging;

import com.smartorder.orderservice.event.OrderCreatedEvent;
import com.smartorder.orderservice.event.OrderEventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Real Kafka implementation of the publisher. Active when app.kafka.enabled=true.
 * send() is async; errors are logged by Spring Kafka's producer listener.
 */
@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class KafkaOrderEventPublisher implements OrderEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaOrderEventPublisher.class);

    private final KafkaTemplate<Object, Object> kafkaTemplate;
    private final String topic;

    public KafkaOrderEventPublisher(KafkaTemplate<Object, Object> kafkaTemplate,
                                    @Value("${app.kafka.topic-order-events}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @Override
    public void publishOrderCreated(OrderCreatedEvent event) {
        kafkaTemplate.send(topic, String.valueOf(event.orderId()), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish OrderCreatedEvent for order {}", event.orderId(), ex);
                    } else {
                        log.info("OrderCreatedEvent for order {} published to {} partition {}",
                                event.orderId(), topic, result.getRecordMetadata().partition());
                    }
                });
    }
}
