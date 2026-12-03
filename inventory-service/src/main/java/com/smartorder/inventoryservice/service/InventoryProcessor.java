package com.smartorder.inventoryservice.service;

import com.smartorder.inventoryservice.domain.ProcessedOrder;
import com.smartorder.inventoryservice.domain.Product;
import com.smartorder.inventoryservice.event.InventoryEventPublisher;
import com.smartorder.inventoryservice.event.InventoryEvents;
import com.smartorder.inventoryservice.repository.ProcessedOrderRepository;
import com.smartorder.inventoryservice.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Core event handler: checks and reserves stock for an incoming order.
 *
 * All products are locked (SELECT ... FOR UPDATE) inside a single transaction,
 * so two concurrent orders can never oversell the same product. The order id is
 * recorded in processed_orders, making the whole operation idempotent when
 * Kafka redelivers the same event.
 */
@Service
public class InventoryProcessor {

    private static final Logger log = LoggerFactory.getLogger(InventoryProcessor.class);

    private final ProductRepository productRepository;
    private final ProcessedOrderRepository processedOrderRepository;
    private final InventoryEventPublisher eventPublisher;

    public InventoryProcessor(ProductRepository productRepository,
                              ProcessedOrderRepository processedOrderRepository,
                              InventoryEventPublisher eventPublisher) {
        this.productRepository = productRepository;
        this.processedOrderRepository = processedOrderRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void processOrder(InventoryEvents.OrderCreatedEvent event) {
        Long orderId = event.orderId();

        if (processedOrderRepository.existsByOrderId(orderId)) {
            log.info("Order {} already processed, duplicate event ignored", orderId);
            return;
        }

        // Aggregate requested quantity per product (multi-line safety)
        Map<Long, Integer> requested = new HashMap<>();
        for (var item : event.items()) {
            requested.merge(item.productId(), item.quantity(), Integer::sum);
        }

        // Phase 1: lock every product and validate availability
        List<Product> products = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : requested.entrySet()) {
            Product product = productRepository.findByIdForUpdate(entry.getKey()).orElse(null);
            if (product == null) {
                reject(orderId, "Unknown product: " + entry.getKey());
                return;
            }
            if (product.getAvailableQuantity() < entry.getValue()) {
                reject(orderId, String.format("Insufficient stock for product %d: requested %d, available %d",
                        entry.getKey(), entry.getValue(), product.getAvailableQuantity()));
                return;
            }
            products.add(product);
        }

        // Phase 2: all checks passed - deduct and confirm
        for (Map.Entry<Long, Integer> entry : requested.entrySet()) {
            products.stream()
                    .filter(p -> p.getId().equals(entry.getKey()))
                    .findFirst()
                    .ifPresent(p -> p.setAvailableQuantity(p.getAvailableQuantity() - entry.getValue()));
        }
        markProcessed(orderId, "CONFIRMED");
        eventPublisher.publishOrderResult(InventoryEvents.OrderResultEvent.confirmed(orderId));
        log.info("Order {} confirmed, stock reserved", orderId);
    }

    private void reject(Long orderId, String reason) {
        markProcessed(orderId, "REJECTED");
        eventPublisher.publishOrderResult(InventoryEvents.OrderResultEvent.rejected(orderId, reason));
        log.info("Order {} rejected: {}", orderId, reason);
    }

    private void markProcessed(Long orderId, String result) {
        ProcessedOrder processed = new ProcessedOrder();
        processed.setOrderId(orderId);
        processed.setResult(result);
        processedOrderRepository.save(processed);
    }
}
