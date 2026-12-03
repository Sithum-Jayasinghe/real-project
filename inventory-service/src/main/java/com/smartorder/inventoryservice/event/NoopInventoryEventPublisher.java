package com.smartorder.inventoryservice.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Placeholder publisher until the Kafka producer is wired in Stage 5.
 * Active only while app.kafka.enabled is false.
 */
@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "false", matchIfMissing = true)
public class NoopInventoryEventPublisher implements InventoryEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(NoopInventoryEventPublisher.class);

    @Override
    public void publishOrderResult(InventoryEvents.OrderResultEvent event) {
        log.warn("Kafka producer not configured yet - OrderResultEvent for order {} not published",
                event.orderId());
    }
}
