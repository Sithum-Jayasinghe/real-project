package com.smartorder.inventoryservice.service;

import com.smartorder.inventoryservice.domain.Product;
import com.smartorder.inventoryservice.dto.ProductDtos.*;
import com.smartorder.inventoryservice.exception.InventoryExceptions;
import com.smartorder.inventoryservice.repository.ProductRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    @Test
    @DisplayName("createProduct saves a new product")
    void createProduct_saves() {
        when(productRepository.existsByProductName("USB-C Hub")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setId(10L);
            return p;
        });

        ProductResponse response = productService.createProduct(new CreateProductRequest(
                "USB-C Hub", "7-in-1 hub", new BigDecimal("45.00"), 50));

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.productName()).isEqualTo("USB-C Hub");
        assertThat(response.availableQuantity()).isEqualTo(50);
    }

    @Test
    @DisplayName("createProduct with duplicate name throws DuplicateProductException")
    void createProduct_duplicateName_throws() {
        when(productRepository.existsByProductName("USB-C Hub")).thenReturn(true);

        assertThatThrownBy(() -> productService.createProduct(new CreateProductRequest(
                "USB-C Hub", null, new BigDecimal("45.00"), 50)))
                .isInstanceOf(InventoryExceptions.DuplicateProductException.class);

        verify(productRepository, never()).save(any());
    }

    @Test
    @DisplayName("getProductById with unknown id throws ProductNotFoundException")
    void getProductById_unknown_throws() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductById(99L))
                .isInstanceOf(InventoryExceptions.ProductNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("updateProduct updates fields of an existing product")
    void updateProduct_updates() {
        Product existing = product(5L, "Old Name", 10);
        when(productRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(productRepository.findByProductName("New Name")).thenReturn(Optional.empty());
        when(productRepository.save(any(Product.class))).thenReturn(existing);

        ProductResponse response = productService.updateProduct(5L, new UpdateProductRequest(
                "New Name", "updated", new BigDecimal("49.99"), 25));

        assertThat(response.productName()).isEqualTo("New Name");
        assertThat(response.availableQuantity()).isEqualTo(25);
    }

    @Test
    @DisplayName("updateProduct to another product's name throws DuplicateProductException")
    void updateProduct_nameCollision_throws() {
        Product existing = product(5L, "Old Name", 10);
        Product other = product(7L, "New Name", 3);
        when(productRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(productRepository.findByProductName("New Name")).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> productService.updateProduct(5L, new UpdateProductRequest(
                "New Name", null, new BigDecimal("10.00"), 10)))
                .isInstanceOf(InventoryExceptions.DuplicateProductException.class);
    }

    @Test
    @DisplayName("getStock reports inStock correctly")
    void getStock_reportsAvailability() {
        Product product = product(3L, "Wireless Mouse", 0);
        when(productRepository.findById(3L)).thenReturn(Optional.of(product));

        StockResponse stock = productService.getStock(3L);

        assertThat(stock.availableQuantity()).isZero();
        assertThat(stock.inStock()).isFalse();
    }

    @Test
    @DisplayName("getStock with unknown id throws ProductNotFoundException")
    void getStock_unknown_throws() {
        when(productRepository.findById(anyLong())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getStock(42L))
                .isInstanceOf(InventoryExceptions.ProductNotFoundException.class);
    }

    private Product product(Long id, String name, int qty) {
        Product p = new Product();
        p.setId(id);
        p.setProductName(name);
        p.setPrice(new BigDecimal("10.00"));
        p.setAvailableQuantity(qty);
        return p;
    }
}
