package com.smartorder.inventoryservice.messaging;

import com.smartorder.inventoryservice.event.InventoryEvents;
import com.smartorder.inventoryservice.service.InventoryProcessor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumes OrderCreatedEvent from the order-events topic and delegates to the
 * InventoryProcessor, which checks and reserves stock. Processing is idempotent
 * (processed_orders table), so Kafka redelivery is harmless.
 */
@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class OrderCreatedConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderCreatedConsumer.class);

    private final InventoryProcessor processor;

    public OrderCreatedConsumer(InventoryProcessor processor) {
        this.processor = processor;
    }

    @KafkaListener(topics = "${app.kafka.topic-order-events}",
            containerFactory = "kafkaListenerContainerFactory")
    public void onOrderCreated(ConsumerRecord<String, InventoryEvents.OrderCreatedEvent> record) {
        InventoryEvents.OrderCreatedEvent event = record.value();
        log.info("Received OrderCreatedEvent for order {} (partition {}, offset {})",
                event.orderId(), record.partition(), record.offset());
        try {
            processor.processOrder(event);
        } catch (Exception ex) {
            log.error("Failed to process order {}", event.orderId(), ex);
        }
    }
}
