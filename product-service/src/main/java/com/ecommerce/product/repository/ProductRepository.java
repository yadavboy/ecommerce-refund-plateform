package com.ecommerce.product.repository;

import com.ecommerce.product.entity.Product;
import com.ecommerce.product.enums.ProductStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    /**
     * Retrieves products by their current status.
     */
    List<Product> findByStatus(ProductStatus status);

    /**
     * Checks whether a product name already exists.
     */
    boolean existsByProductNameIgnoreCase(String productName);
}