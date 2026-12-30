package com.ecommerce.product.controller;

import com.ecommerce.product.dto.ProductRequest;
import com.ecommerce.product.dto.ProductResponse;
import com.ecommerce.product.enums.ProductStatus;
import com.ecommerce.product.service.ProductService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    /** Creates a new product. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse createProduct(
            @Valid @RequestBody ProductRequest request) {

        return productService.createProduct(request);
    }

    /** Retrieves product details using product ID. */
    @GetMapping("/{productId}")
    public ProductResponse getProduct(
            @PathVariable("productId") Long productId) {

        return productService.getProduct(productId);
    }

    /** Retrieves all products. */
    @GetMapping
    public List<ProductResponse> getAllProducts() {

        return productService.getAllProducts();
    }

    /** Updates existing product information. */
    @PutMapping("/{productId}")
    public ProductResponse updateProduct(
            @PathVariable("productId") Long productId,
            @Valid @RequestBody ProductRequest request) {

        return productService.updateProduct(productId, request);
    }

    /** Updates the status of an existing product. */
    @PatchMapping("/{productId}/status")
    public ProductResponse updateProductStatus(
            @PathVariable("productId") Long productId,
            @RequestParam("status") ProductStatus status) {

        return productService.updateProductStatus(productId, status);
    }

    /** Checks whether the requested product quantity is available. */
    @GetMapping("/{productId}/availability")
    public boolean checkAvailability(
            @PathVariable("productId") Long productId,
            @RequestParam("quantity") Integer quantity) {

        return productService.checkAvailability(productId, quantity);
    }
}