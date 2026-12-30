package com.ecommerce.product.service;

import com.ecommerce.product.dto.ProductRequest;
import com.ecommerce.product.dto.ProductResponse;
import com.ecommerce.product.enums.ProductStatus;

import java.util.List;

public interface ProductService {

    /** Registers a new product. */
    ProductResponse createProduct(ProductRequest request);

    /** Retrieves product details using product ID. */
    ProductResponse getProduct(Long productId);

    /** Retrieves all products. */
    List<ProductResponse> getAllProducts();

    /** Updates existing product information. */
    ProductResponse updateProduct(Long productId, ProductRequest request);

    /** Updates the status of an existing product. */
    ProductResponse updateProductStatus(Long productId, ProductStatus status);

    /** Checks whether the requested product quantity is available. */
    boolean checkAvailability(Long productId, Integer quantity);
}