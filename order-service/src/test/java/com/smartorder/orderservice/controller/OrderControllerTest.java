package com.smartorder.orderservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartorder.orderservice.domain.OrderStatus;
import com.smartorder.orderservice.dto.CreateOrderRequest;
import com.smartorder.orderservice.dto.OrderItemRequest;
import com.smartorder.orderservice.dto.OrderResponse;
import com.smartorder.orderservice.exception.GlobalExceptionHandler;
import com.smartorder.orderservice.exception.OrderNotFoundException;
import com.smartorder.orderservice.service.OrderService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = OrderController.class)
@Import(GlobalExceptionHandler.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private OrderService orderService;

    @Test
    @DisplayName("POST /api/orders with valid body returns 201 with the order")
    void createOrder_valid_returns201() throws Exception {
        CreateOrderRequest request = new CreateOrderRequest(
                "Sithum Jayasinghe", "sithum@example.com",
                List.of(new OrderItemRequest(1L, 2, new BigDecimal("25.50"))));
        OrderResponse response = new OrderResponse(
                1L, "Sithum Jayasinghe", "sithum@example.com",
                new BigDecimal("51.00"), OrderStatus.PENDING,
                LocalDateTime.now(), List.of());
        given(orderService.createOrder(any(CreateOrderRequest.class))).willReturn(response);

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalAmount").value(51.00));
    }

    @Test
    @DisplayName("POST /api/orders with missing email returns 400")
    void createOrder_invalidEmail_returns400() throws Exception {
        CreateOrderRequest request = new CreateOrderRequest(
                "Sithum Jayasinghe", "not-an-email",
                List.of(new OrderItemRequest(1L, 2, new BigDecimal("25.50"))));

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("POST /api/orders with empty items returns 400")
    void createOrder_emptyItems_returns400() throws Exception {
        CreateOrderRequest request = new CreateOrderRequest(
                "Sithum Jayasinghe", "sithum@example.com", List.of());

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET /api/orders/{id} for unknown id returns 404")
    void getOrderById_unknown_returns404() throws Exception {
        given(orderService.getOrderById(99L)).willThrow(new OrderNotFoundException(99L));

        mockMvc.perform(get("/api/orders/{id}", 99L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Order with id 99 not found"));
    }

    @Test
    @DisplayName("GET /api/orders returns the list of orders")
    void getAllOrders_returnsList() throws Exception {
        OrderResponse response = new OrderResponse(
                1L, "Sithum Jayasinghe", "sithum@example.com",
                new BigDecimal("51.00"), OrderStatus.CONFIRMED,
                LocalDateTime.now(), List.of());
        given(orderService.getAllOrders()).willReturn(List.of(response));

        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].status").value("CONFIRMED"));
    }
}
