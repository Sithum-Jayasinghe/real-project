package com.smartorder.inventoryservice.domain;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Idempotency record: every order id that the Inventory Service has already
 * handled. If Kafka redelivers an event, we detect the duplicate here and
 * skip processing, preventing a double stock deduction.
 */
@Entity
@Table(name = "processed_orders")
public class ProcessedOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false, unique = true)
    private Long orderId;

    @Column(nullable = false, length = 20)
    private String result;   // CONFIRMED or REJECTED

    @Column(name = "processed_at", nullable = false, updatable = false)
    private LocalDateTime processedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }

    public LocalDateTime getProcessedAt() { return processedAt; }
    public void setProcessedAt(LocalDateTime processedAt) { this.processedAt = processedAt; }
}
