package com.smartorder.inventoryservice.event;

import java.math.BigDecimal;
import java.util.List;

public final class InventoryEvents {
    private InventoryEvents() {}

    /** Consumed from Kafka topic "order-events" (published by the Order Service). */
    public record OrderCreatedEvent(
            Long orderId,
            List<Item> items
    ) {
        public record Item(
                Long productId,
                Integer quantity,
                BigDecimal unitPrice
        ) {}
    }

    /** Published to Kafka topic "inventory-events" after processing an order. */
    public record OrderResultEvent(
            Long orderId,
            String result,   // CONFIRMED or REJECTED
            String reason
    ) {
        public static OrderResultEvent confirmed(Long orderId) {
            return new OrderResultEvent(orderId, "CONFIRMED", null);
        }

        public static OrderResultEvent rejected(Long orderId, String reason) {
            return new OrderResultEvent(orderId, "REJECTED", reason);
        }
    }
}
