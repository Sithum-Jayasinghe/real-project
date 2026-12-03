package com.smartorder.orderservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

public record CreateOrderRequest(

        @NotBlank(message = "customerName is required")
        @Size(max = 100)
        String customerName,

        @NotBlank(message = "customerEmail is required")
        @Email(message = "customerEmail must be a valid email address")
        @Size(max = 150)
        String customerEmail,

        @NotEmpty(message = "items must contain at least one item")
        @Valid
        List<OrderItemRequest> items
) {
}
