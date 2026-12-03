package com.smartorder.inventoryservice.service;

import com.smartorder.inventoryservice.domain.Product;
import com.smartorder.inventoryservice.dto.ProductDtos.*;
import com.smartorder.inventoryservice.exception.InventoryExceptions;
import com.smartorder.inventoryservice.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    public ProductResponse createProduct(CreateProductRequest request) {
        if (productRepository.existsByProductName(request.productName())) {
            throw new InventoryExceptions.DuplicateProductException(request.productName());
        }
        Product product = new Product();
        applyDetails(product, request.productName(), request.description(),
                request.price(), request.availableQuantity());
        return toResponse(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts() {
        return productRepository.findAllByOrderByProductNameAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        return toResponse(requireProduct(id));
    }

    @Transactional
    public ProductResponse updateProduct(Long id, UpdateProductRequest request) {
        Product product = requireProduct(id);

        // Name change must not collide with another product's name
        Optional<Product> byName = productRepository.findByProductName(request.productName());
        if (byName.isPresent() && !byName.get().getId().equals(id)) {
            throw new InventoryExceptions.DuplicateProductException(request.productName());
        }
        applyDetails(product, request.productName(), request.description(),
                request.price(), request.availableQuantity());
        return toResponse(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    public StockResponse getStock(Long id) {
        Product product = requireProduct(id);
        return new StockResponse(
                product.getId(),
                product.getProductName(),
                product.getAvailableQuantity(),
                product.getAvailableQuantity() > 0
        );
    }

    private Product requireProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new InventoryExceptions.ProductNotFoundException(id));
    }

    private void applyDetails(Product product, String name, String description,
                              java.math.BigDecimal price, Integer quantity) {
        product.setProductName(name);
        product.setDescription(description);
        product.setPrice(price);
        product.setAvailableQuantity(quantity);
    }

    private ProductResponse toResponse(Product p) {
        return new ProductResponse(p.getId(), p.getProductName(), p.getDescription(),
                p.getPrice(), p.getAvailableQuantity(), p.getCreatedAt(), p.getUpdatedAt());
    }
}
