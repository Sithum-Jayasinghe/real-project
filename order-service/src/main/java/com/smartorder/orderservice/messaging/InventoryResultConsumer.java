package com.smartorder.orderservice.messaging;

import com.smartorder.orderservice.event.InventoryResultEvent;
import com.smartorder.orderservice.service.OrderService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumes the result of inventory processing for each order (topic:
 * inventory-events) and updates the order status to CONFIRMED or REJECTED.
 * The service layer is idempotent, so a redelivered event is harmless.
 */
@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class InventoryResultConsumer {

    private static final Logger log = LoggerFactory.getLogger(InventoryResultConsumer.class);

    private final OrderService orderService;

    public InventoryResultConsumer(OrderService orderService) {
        this.orderService = orderService;
    }

    @KafkaListener(topics = "${app.kafka.topic-inventory-events}",
            containerFactory = "kafkaListenerContainerFactory")
    public void onInventoryResult(ConsumerRecord<String, InventoryResultEvent> record) {
        InventoryResultEvent event = record.value();
        log.info("Received inventory result for order {} (partition {}, offset {}): {}",
                event.orderId(), record.partition(), record.offset(), event.result());
        try {
            orderService.applyInventoryResult(event.orderId(), event.result(), event.reason());
        } catch (Exception ex) {
            // Log and swallow: the record will not be reprocessed, but a duplicate
            // result event for the same order is safely ignored on redelivery.
            log.error("Failed to apply inventory result for order {}", event.orderId(), ex);
        }
    }
}
