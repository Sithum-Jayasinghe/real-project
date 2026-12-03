package com.smartorder.orderservice.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Placeholder publisher used until the Kafka producer is wired in Stage 5.
 * Keeps the service runnable (and unit-testable) without a broker.
 * Active only while app.kafka.enabled is false.
 */
@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "false", matchIfMissing = true)
public class NoopOrderEventPublisher implements OrderEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(NoopOrderEventPublisher.class);

    @Override
    public void publishOrderCreated(OrderCreatedEvent event) {
        log.warn("Kafka producer not configured yet - OrderCreatedEvent for order {} not published", event.orderId());
    }
}
