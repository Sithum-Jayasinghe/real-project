package com.smartorder.orderservice.event;

/**
 * Event consumed from Kafka topic "inventory-events".
 * The Inventory Service publishes it after checking stock for an order.
 */
public record InventoryResultEvent(
        Long orderId,
        String result,       // "CONFIRMED" or "REJECTED"
        String reason        // populated on rejection, e.g. "Insufficient stock for product 2"
) {
    public boolean isConfirmed() { return "CONFIRMED".equals(result); }
}
