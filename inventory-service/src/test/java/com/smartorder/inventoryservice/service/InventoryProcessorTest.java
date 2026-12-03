package com.smartorder.inventoryservice.service;

import com.smartorder.inventoryservice.domain.Product;
import com.smartorder.inventoryservice.event.InventoryEventPublisher;
import com.smartorder.inventoryservice.event.InventoryEvents;
import com.smartorder.inventoryservice.repository.ProcessedOrderRepository;
import com.smartorder.inventoryservice.repository.ProductRepository;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryProcessorTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProcessedOrderRepository processedOrderRepository;

    @Mock
    private InventoryEventPublisher eventPublisher;

    @InjectMocks
    private InventoryProcessor processor;

    @Test
    @DisplayName("order with enough stock is confirmed and stock is deducted")
    void processOrder_enoughStock_confirmed() {
        Product laptop = product(1L, 10);
        Product hub = product(3L, 50);
        when(processedOrderRepository.existsByOrderId(1L)).thenReturn(false);
        when(productRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(laptop));
        when(productRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(hub));

        processor.processOrder(orderEvent(1L, List.of(item(1L, 2), item(3L, 1))));

        assertThat(laptop.getAvailableQuantity()).isEqualTo(8);
        assertThat(hub.getAvailableQuantity()).isEqualTo(49);

        ArgumentCaptor<InventoryEvents.OrderResultEvent> captor =
                ArgumentCaptor.forClass(InventoryEvents.OrderResultEvent.class);
        verify(eventPublisher).publishOrderResult(captor.capture());
        assertThat(captor.getValue().result()).isEqualTo("CONFIRMED");

        verify(processedOrderRepository).save(any());
    }

    @Test
    @DisplayName("order with insufficient stock is rejected and stock is untouched")
    void processOrder_insufficientStock_rejected() {
        Product laptop = product(1L, 1);
        when(processedOrderRepository.existsByOrderId(2L)).thenReturn(false);
        when(productRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(laptop));

        processor.processOrder(orderEvent(2L, List.of(item(1L, 5))));

        assertThat(laptop.getAvailableQuantity()).isEqualTo(1); // unchanged

        ArgumentCaptor<InventoryEvents.OrderResultEvent> captor =
                ArgumentCaptor.forClass(InventoryEvents.OrderResultEvent.class);
        verify(eventPublisher).publishOrderResult(captor.capture());
        assertThat(captor.getValue().result()).isEqualTo("REJECTED");
        assertThat(captor.getValue().reason()).contains("Insufficient stock");
    }

    @Test
    @DisplayName("order with unknown product is rejected")
    void processOrder_unknownProduct_rejected() {
        when(processedOrderRepository.existsByOrderId(3L)).thenReturn(false);
        when(productRepository.findByIdForUpdate(999L)).thenReturn(Optional.empty());

        processor.processOrder(orderEvent(3L, List.of(item(999L, 1))));

        ArgumentCaptor<InventoryEvents.OrderResultEvent> captor =
                ArgumentCaptor.forClass(InventoryEvents.OrderResultEvent.class);
        verify(eventPublisher).publishOrderResult(captor.capture());
        assertThat(captor.getValue().result()).isEqualTo("REJECTED");
        assertThat(captor.getValue().reason()).contains("Unknown product");
    }

    @Test
    @DisplayName("duplicate event (already processed order) does not deduct stock again")
    void processOrder_duplicateEvent_noDeduction() {
        when(processedOrderRepository.existsByOrderId(1L)).thenReturn(true);

        processor.processOrder(orderEvent(1L, List.of(item(1L, 2))));

        verify(productRepository, never()).findByIdForUpdate(any());
        verify(eventPublisher, never()).publishOrderResult(any());
        verify(processedOrderRepository, never()).save(any());
    }

    private InventoryEvents.OrderCreatedEvent orderEvent(Long orderId, List<InventoryEvents.OrderCreatedEvent.Item> items) {
        return new InventoryEvents.OrderCreatedEvent(orderId, items);
    }

    private InventoryEvents.OrderCreatedEvent.Item item(Long productId, int qty) {
        return new InventoryEvents.OrderCreatedEvent.Item(productId, qty, new BigDecimal("10.00"));
    }

    private Product product(Long id, int qty) {
        Product p = new Product();
        p.setId(id);
        p.setProductName("P" + id);
        p.setPrice(new BigDecimal("10.00"));
        p.setAvailableQuantity(qty);
        return p;
    }
}
