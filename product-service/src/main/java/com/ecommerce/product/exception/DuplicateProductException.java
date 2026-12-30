package com.ecommerce.product.exception;

public class DuplicateProductException extends RuntimeException {

    public DuplicateProductException(String productName) {
        super("Product already exists: " + productName);
    }
}