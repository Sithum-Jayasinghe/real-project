package com.smartorder.orderservice.domain;

/**
 * Lifecycle of an order.
 * PENDING  - saved, waiting for the Inventory Service decision.
 * CONFIRMED - stock was reserved.
 * REJECTED - stock was insufficient or a product was unknown.
 */
public enum OrderStatus {
    PENDING,
    CONFIRMED,
    REJECTED
}
