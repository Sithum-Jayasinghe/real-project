package com.smartorder.orderservice.event;

import java.math.BigDecimal;
import java.util.List;

/**
 * Event published to Kafka topic "order-events" whenever a new order is created.
 * The Inventory Service consumes this to check and reserve stock.
 */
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
