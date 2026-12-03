package com.smartorder.inventoryservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartorder.inventoryservice.dto.ProductDtos.*;
import com.smartorder.inventoryservice.exception.GlobalExceptionHandler;
import com.smartorder.inventoryservice.exception.InventoryExceptions;
import com.smartorder.inventoryservice.service.ProductService;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = ProductController.class)
@Import(GlobalExceptionHandler.class)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProductService productService;

    @Test
    @DisplayName("POST /api/products with valid body returns 201")
    void createProduct_valid_returns201() throws Exception {
        CreateProductRequest request = new CreateProductRequest(
                "USB-C Hub", "7-in-1 hub", new BigDecimal("45.00"), 50);
        ProductResponse response = new ProductResponse(5L, "USB-C Hub", "7-in-1 hub",
                new BigDecimal("45.00"), 50, LocalDateTime.now(), LocalDateTime.now());
        given(productService.createProduct(any())).willReturn(response);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.productName").value("USB-C Hub"));
    }

    @Test
    @DisplayName("POST /api/products with negative price returns 400")
    void createProduct_negativePrice_returns400() throws Exception {
        CreateProductRequest request = new CreateProductRequest(
                "Bad", null, new BigDecimal("-5.00"), 10);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/products with duplicate name returns 409")
    void createProduct_duplicate_returns409() throws Exception {
        CreateProductRequest request = new CreateProductRequest(
                "USB-C Hub", null, new BigDecimal("45.00"), 50);
        given(productService.createProduct(any()))
                .willThrow(new InventoryExceptions.DuplicateProductException("USB-C Hub"));

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    @DisplayName("GET /api/products/{id} for unknown id returns 404")
    void getProductById_unknown_returns404() throws Exception {
        given(productService.getProductById(99L))
                .willThrow(new InventoryExceptions.ProductNotFoundException(99L));

        mockMvc.perform(get("/api/products/{id}", 99L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Product with id 99 not found"));
    }

    @Test
    @DisplayName("PUT /api/products/{id} updates and returns the product")
    void updateProduct_returnsUpdated() throws Exception {
        UpdateProductRequest request = new UpdateProductRequest(
                "USB-C Hub v2", "updated", new BigDecimal("49.00"), 60);
        ProductResponse response = new ProductResponse(5L, "USB-C Hub v2", "updated",
                new BigDecimal("49.00"), 60, LocalDateTime.now(), LocalDateTime.now());
        given(productService.updateProduct(eq(5L), any())).willReturn(response);

        mockMvc.perform(put("/api/products/{id}", 5L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productName").value("USB-C Hub v2"));
    }

    @Test
    @DisplayName("GET /api/products/{id}/stock returns stock info")
    void getStock_returnsStock() throws Exception {
        given(productService.getStock(1L)).willReturn(
                new StockResponse(1L, "Laptop Pro 15", 10, true));

        mockMvc.perform(get("/api/products/{id}/stock", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableQuantity").value(10))
                .andExpect(jsonPath("$.inStock").value(true));
    }

    @Test
    @DisplayName("GET /api/products returns the list")
    void getAllProducts_returnsList() throws Exception {
        given(productService.getAllProducts()).willReturn(List.of(
                new ProductResponse(1L, "Laptop Pro 15", null, new BigDecimal("1250.00"),
                        10, LocalDateTime.now(), LocalDateTime.now())));

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").value(1));
    }
}
