package com.smartorder.inventoryservice.messaging;

import com.smartorder.inventoryservice.event.InventoryEventPublisher;
import com.smartorder.inventoryservice.event.InventoryEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Real Kafka implementation of the publisher. Active when app.kafka.enabled=true.
 */
@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class KafkaInventoryEventPublisher implements InventoryEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaInventoryEventPublisher.class);

    private final KafkaTemplate<Object, Object> kafkaTemplate;
    private final String topic;

    public KafkaInventoryEventPublisher(KafkaTemplate<Object, Object> kafkaTemplate,
                                        @Value("${app.kafka.topic-inventory-events}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @Override
    public void publishOrderResult(InventoryEvents.OrderResultEvent event) {
        kafkaTemplate.send(topic, String.valueOf(event.orderId()), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish OrderResultEvent for order {}", event.orderId(), ex);
                    } else {
                        log.info("OrderResultEvent for order {} published to {} partition {}",
                                event.orderId(), topic, result.getRecordMetadata().partition());
                    }
                });
    }
}
