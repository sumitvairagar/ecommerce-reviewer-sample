package com.ecommerce.order.service;

public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(String sku, int quantity) {
        super("Insufficient stock for sku=" + sku + ", requested=" + quantity);
    }
}
