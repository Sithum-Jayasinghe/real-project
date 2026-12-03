package com.smartorder.orderservice.service;

import com.smartorder.orderservice.domain.Order;
import com.smartorder.orderservice.domain.OrderStatus;
import com.smartorder.orderservice.dto.CreateOrderRequest;
import com.smartorder.orderservice.dto.OrderItemRequest;
import com.smartorder.orderservice.dto.OrderResponse;
import com.smartorder.orderservice.event.OrderCreatedEvent;
import com.smartorder.orderservice.event.OrderEventPublisher;
import com.smartorder.orderservice.exception.OrderNotFoundException;
import com.smartorder.orderservice.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderEventPublisher eventPublisher;

    @InjectMocks
    private OrderService orderService;

    private CreateOrderRequest request;

    @BeforeEach
    void setUp() {
        request = new CreateOrderRequest(
                "Sithum Jayasinghe",
                "sithum@example.com",
                List.of(
                        new OrderItemRequest(1L, 2, new BigDecimal("25.50")),
                        new OrderItemRequest(2L, 1, new BigDecimal("85.00"))
                )
        );
    }

    @Test
    @DisplayName("createOrder saves order as PENDING with correct total and publishes event")
    void createOrder_savesAndPublishes() {
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(1L);
            // simulate JPA persisting generated ids on children
            o.getItems().forEach(i -> i.setId((long) (o.getItems().indexOf(i) + 1)));
            return o;
        });

        OrderResponse response = orderService.createOrder(request);

        assertThat(response.status()).isEqualTo(OrderStatus.PENDING);
        // 2 * 25.50 + 1 * 85.00 = 136.00
        assertThat(response.totalAmount()).isEqualByComparingTo(new BigDecimal("136.00"));
        assertThat(response.items()).hasSize(2);

        ArgumentCaptor<OrderCreatedEvent> captor = ArgumentCaptor.forClass(OrderCreatedEvent.class);
        verify(eventPublisher, times(1)).publishOrderCreated(captor.capture());
        assertThat(captor.getValue().orderId()).isEqualTo(1L);
        assertThat(captor.getValue().items()).hasSize(2);
    }

    @Test
    @DisplayName("getOrderById throws OrderNotFoundException for unknown id")
    void getOrderById_unknownId_throws() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.getOrderById(99L))
                .isInstanceOf(OrderNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("applyInventoryResult CONFIRMED moves a PENDING order to CONFIRMED")
    void applyResult_confirms() {
        Order order = pendingOrder(1L, OrderStatus.PENDING);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenReturn(order);

        orderService.applyInventoryResult(1L, "CONFIRMED", null);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
    }

    @Test
    @DisplayName("applyInventoryResult REJECTED moves a PENDING order to REJECTED")
    void applyResult_rejects() {
        Order order = pendingOrder(2L, OrderStatus.PENDING);
        when(orderRepository.findById(2L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenReturn(order);

        orderService.applyInventoryResult(2L, "REJECTED", "Insufficient stock for product 1");

        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
    }

    @Test
    @DisplayName("duplicate result event is ignored (idempotency)")
    void applyResult_duplicateEvent_ignored() {
        Order order = pendingOrder(3L, OrderStatus.CONFIRMED);
        when(orderRepository.findById(3L)).thenReturn(Optional.of(order));

        orderService.applyInventoryResult(3L, "REJECTED", "late duplicate event");

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED); // unchanged
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    @DisplayName("result event for unknown order is ignored")
    void applyResult_unknownOrder_ignored() {
        when(orderRepository.findById(404L)).thenReturn(Optional.empty());

        orderService.applyInventoryResult(404L, "CONFIRMED", null);

        verify(orderRepository, never()).save(any(Order.class));
    }

    private Order pendingOrder(Long id, OrderStatus status) {
        Order order = new Order();
        order.setId(id);
        order.setCustomerName("Test Customer");
        order.setCustomerEmail("test@example.com");
        order.setTotalAmount(new BigDecimal("50.00"));
        order.setStatus(status);
        return order;
    }
}
