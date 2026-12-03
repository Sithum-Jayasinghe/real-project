package com.smartorder.orderservice.service;

import com.smartorder.orderservice.domain.Order;
import com.smartorder.orderservice.domain.OrderItem;
import com.smartorder.orderservice.domain.OrderStatus;
import com.smartorder.orderservice.dto.CreateOrderRequest;
import com.smartorder.orderservice.dto.OrderMapper;
import com.smartorder.orderservice.dto.OrderResponse;
import com.smartorder.orderservice.event.OrderCreatedEvent;
import com.smartorder.orderservice.event.OrderEventPublisher;
import com.smartorder.orderservice.exception.OrderNotFoundException;
import com.smartorder.orderservice.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Business logic for orders. Creating an order is transactional:
 * order + items are committed together, and only after a successful commit
 * is the OrderCreated event published.
 */
@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final OrderEventPublisher eventPublisher;

    public OrderService(OrderRepository orderRepository, OrderEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        Order order = new Order();
        order.setCustomerName(request.customerName());
        order.setCustomerEmail(request.customerEmail());
        order.setStatus(OrderStatus.PENDING);

        BigDecimal total = BigDecimal.ZERO;
        for (var itemReq : request.items()) {
            OrderItem item = new OrderItem();
            item.setProductId(itemReq.productId());
            item.setQuantity(itemReq.quantity());
            item.setUnitPrice(itemReq.unitPrice());
            order.addItem(item);
            total = total.add(itemReq.unitPrice()
                    .multiply(BigDecimal.valueOf(itemReq.quantity())));
        }
        order.setTotalAmount(total);

        Order saved = orderRepository.save(order);
        log.info("Order {} saved with status PENDING", saved.getId());

        eventPublisher.publishOrderCreated(toEvent(saved));
        return OrderMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {
        return orderRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(OrderMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id) {
        return orderRepository.findById(id)
                .map(OrderMapper::toResponse)
                .orElseThrow(() -> new OrderNotFoundException(id));
    }

    /**
     * Called when an InventoryResultEvent arrives. Idempotent: an event for an
     * order that is no longer PENDING is ignored (guards against duplicates).
     */
    @Transactional
    public void applyInventoryResult(Long orderId, String result, String reason) {
        Order order = orderRepository.findById(orderId)
                .orElse(null);
        if (order == null) {
            log.warn("Result event for unknown order {} ignored", orderId);
            return;
        }
        if (order.getStatus() != OrderStatus.PENDING) {
            log.info("Duplicate result event for order {} (status {}), ignored",
                    orderId, order.getStatus());
            return;
        }
        if ("CONFIRMED".equals(result)) {
            order.setStatus(OrderStatus.CONFIRMED);
        } else {
            order.setStatus(OrderStatus.REJECTED);
            log.info("Order {} rejected: {}", orderId, reason);
        }
        orderRepository.save(order);
    }

    private OrderCreatedEvent toEvent(Order order) {
        return new OrderCreatedEvent(
                order.getId(),
                order.getItems().stream()
                        .map(i -> new OrderCreatedEvent.Item(
                                i.getProductId(), i.getQuantity(), i.getUnitPrice()))
                        .toList()
        );
    }
}
