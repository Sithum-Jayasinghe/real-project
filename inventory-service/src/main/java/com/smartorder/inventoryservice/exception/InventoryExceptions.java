package com.smartorder.inventoryservice.exception;

public class InventoryExceptions {

    public static class ProductNotFoundException extends RuntimeException {
        public ProductNotFoundException(Long id) {
            super("Product with id " + id + " not found");
        }
    }

    public static class DuplicateProductException extends RuntimeException {
        public DuplicateProductException(String name) {
            super("Product with name '" + name + "' already exists");
        }
    }

    public static class InsufficientStockException extends RuntimeException {
        public InsufficientStockException(Long productId, int requested, int available) {
            super(String.format("Insufficient stock for product %d: requested %d, available %d",
                    productId, requested, available));
        }
    }
}
