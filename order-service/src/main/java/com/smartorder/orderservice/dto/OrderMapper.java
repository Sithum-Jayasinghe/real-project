package com.smartorder.orderservice.dto;

import com.smartorder.orderservice.domain.Order;
import com.smartorder.orderservice.domain.OrderItem;

import java.util.stream.Collectors;

/** Maps entities to API response DTOs. */
public final class OrderMapper {

    private OrderMapper() {}

    public static OrderResponse toResponse(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getCustomerName(),
                order.getCustomerEmail(),
                order.getTotalAmount(),
                order.getStatus(),
                order.getCreatedAt(),
                order.getItems().stream()
                        .map(OrderMapper::toItemResponse)
                        .collect(Collectors.toList())
        );
    }

    public static OrderItemResponse toItemResponse(OrderItem item) {
        return new OrderItemResponse(
                item.getId(),
                item.getProductId(),
                item.getQuantity(),
                item.getUnitPrice()
        );
    }
}
