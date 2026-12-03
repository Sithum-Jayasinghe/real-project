package com.smartorder.orderservice.event;

/**
 * Abstraction over the messaging layer so the service layer stays testable
 * without a running broker. The Kafka implementation is added in Stage 5.
 */
public interface OrderEventPublisher {

    void publishOrderCreated(OrderCreatedEvent event);
}
