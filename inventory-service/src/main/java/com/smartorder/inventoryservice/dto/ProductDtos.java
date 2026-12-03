package com.smartorder.inventoryservice.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class ProductDtos {
    private ProductDtos() {}

    public record CreateProductRequest(
            @NotBlank @Size(max = 150) String productName,
            @Size(max = 500) String description,
            @NotNull @DecimalMin(value = "0.00", message = "price cannot be negative") BigDecimal price,
            @NotNull @Min(value = 0, message = "availableQuantity cannot be negative") Integer availableQuantity
    ) {}

    public record UpdateProductRequest(
            @NotBlank @Size(max = 150) String productName,
            @Size(max = 500) String description,
            @NotNull @DecimalMin(value = "0.00") BigDecimal price,
            @NotNull @Min(value = 0) Integer availableQuantity
    ) {}

    public record ProductResponse(
            Long id,
            String productName,
            String description,
            BigDecimal price,
            Integer availableQuantity,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {}

    public record StockResponse(
            Long productId,
            String productName,
            Integer availableQuantity,
            boolean inStock
    ) {}
}
