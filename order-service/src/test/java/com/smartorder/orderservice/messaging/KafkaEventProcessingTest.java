package com.smartorder.orderservice.messaging;

import com.smartorder.orderservice.domain.Order;
import com.smartorder.orderservice.domain.OrderItem;
import com.smartorder.orderservice.domain.OrderStatus;
import com.smartorder.orderservice.event.InventoryResultEvent;
import com.smartorder.orderservice.repository.OrderRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.annotation.DirtiesContext;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Kafka integration test: publishes a real InventoryResultEvent to an
 * embedded broker and verifies the running consumer updates the order status.
 */
@SpringBootTest
@DirtiesContext
@EmbeddedKafka(partitions = 1, topics = "inventory-events")
class KafkaEventProcessingTest {

    @Autowired
    private KafkaTemplate<Object, Object> kafkaTemplate;

    @Autowired
    private OrderRepository orderRepository;

    @Test
    @DisplayName("InventoryResultEvent consumed from Kafka confirms a PENDING order")
    void inventoryResultEvent_confirmsOrder() throws Exception {
        // given: a PENDING order in the database
        Order order = new Order();
        order.setCustomerName("Kafka Test");
        order.setCustomerEmail("kafka@example.com");
        order.setTotalAmount(new BigDecimal("25.00"));
        OrderItem item = new OrderItem();
        item.setProductId(2L);
        item.setQuantity(1);
        item.setUnitPrice(new BigDecimal("25.00"));
        order.addItem(item);
        Order saved = orderRepository.save(order);

        // when: a CONFIRMED result event is published to the inventory-events topic
        kafkaTemplate.send("inventory-events", String.valueOf(saved.getId()),
                new InventoryResultEvent(saved.getId(), "CONFIRMED", null)).get(10, TimeUnit.SECONDS);

        // then: the consumer flips the order to CONFIRMED
        awaitStatus(saved.getId(), OrderStatus.CONFIRMED);
    }

    @Test
    @DisplayName("InventoryResultEvent consumed from Kafka rejects a PENDING order")
    void inventoryResultEvent_rejectsOrder() throws Exception {
        Order order = new Order();
        order.setCustomerName("Kafka Test");
        order.setCustomerEmail("kafka@example.com");
        order.setTotalAmount(new BigDecimal("25.00"));
        OrderItem item = new OrderItem();
        item.setProductId(2L);
        item.setQuantity(1);
        item.setUnitPrice(new BigDecimal("25.00"));
        order.addItem(item);
        Order saved = orderRepository.save(order);

        kafkaTemplate.send("inventory-events", String.valueOf(saved.getId()),
                new InventoryResultEvent(saved.getId(), "REJECTED", "Insufficient stock for product 2"))
                .get(10, TimeUnit.SECONDS);

        awaitStatus(saved.getId(), OrderStatus.REJECTED);
    }

    /** Polls the database until the order reaches the expected status (max 15s). */
    private void awaitStatus(Long orderId, OrderStatus expected) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 15_000;
        OrderStatus current = null;
        while (System.currentTimeMillis() < deadline) {
            current = orderRepository.findById(orderId).map(Order::getStatus).orElse(null);
            if (current == expected) {
                return;
            }
            Thread.sleep(200);
        }
        assertThat(current).isEqualTo(expected);
    }
}
