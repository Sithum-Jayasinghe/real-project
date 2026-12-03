package com.smartorder.inventoryservice.event;

/**
 * Abstraction over the messaging layer. The Kafka implementation is wired in
 * Stage 5; until then the no-op publisher keeps the service runnable.
 */
public interface InventoryEventPublisher {

    void publishOrderResult(InventoryEvents.OrderResultEvent event);
}
