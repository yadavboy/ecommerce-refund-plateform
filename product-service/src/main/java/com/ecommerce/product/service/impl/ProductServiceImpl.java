package com.ecommerce.product.service.impl;

import com.ecommerce.product.dto.ProductRequest;
import com.ecommerce.product.dto.ProductResponse;
import com.ecommerce.product.entity.Product;
import com.ecommerce.product.enums.ProductStatus;
import com.ecommerce.product.exception.DuplicateProductException;
import com.ecommerce.product.exception.ProductNotFoundException;
import com.ecommerce.product.repository.ProductRepository;
import com.ecommerce.product.service.ProductService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;

    /**
     * Registers a new product.
     */
    @Override
    public ProductResponse createProduct(ProductRequest request) {

        if (productRepository.existsByProductNameIgnoreCase(request.getProductName())) {
            throw new DuplicateProductException(request.getProductName());
        }

        Product product = Product.builder()
                .productName(request.getProductName())
                .description(request.getDescription())
                .price(request.getPrice())
                .availableQuantity(request.getAvailableQuantity())
                .status(request.getAvailableQuantity() > 0
                        ? ProductStatus.ACTIVE
                        : ProductStatus.OUT_OF_STOCK)
                .build();

        return mapToResponse(productRepository.save(product));
    }

    /**
     * Retrieves product details using product ID.
     */
    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long productId) {

        Product product = getProductEntity(productId);
        return mapToResponse(product);
    }

    /**
     * Retrieves all products.
     */
    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts() {

        return productRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    /**
     * Updates existing product information.
     */
    @Override
    public ProductResponse updateProduct(Long productId, ProductRequest request) {

        Product product = getProductEntity(productId);

        product.setProductName(request.getProductName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setAvailableQuantity(request.getAvailableQuantity());

        if (product.getStatus() != ProductStatus.DISCONTINUED) {
            product.setStatus(request.getAvailableQuantity() > 0
                    ? ProductStatus.ACTIVE
                    : ProductStatus.OUT_OF_STOCK);
        }

        return mapToResponse(productRepository.save(product));
    }

    /**
     * Updates the status of an existing product.
     */
    @Override
    public ProductResponse updateProductStatus(Long productId, ProductStatus status) {

        Product product = getProductEntity(productId);

        product.setStatus(status);

        return mapToResponse(productRepository.save(product));
    }

    /**
     * Checks whether the requested product quantity is available.
     */
    @Override
    @Transactional(readOnly = true)
    public boolean checkAvailability(Long productId, Integer quantity) {

        Product product = getProductEntity(productId);

        return product.getStatus() == ProductStatus.ACTIVE
                && product.getAvailableQuantity() >= quantity;
    }

    /**
     * Retrieves a product or throws an exception when it does not exist.
     */
    private Product getProductEntity(Long productId) {

        return productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
    }

    /**
     * Converts a product entity into its response DTO.
     */
    private ProductResponse mapToResponse(Product product) {

        return ProductResponse.builder()
                .productId(product.getProductId())
                .productName(product.getProductName())
                .description(product.getDescription())
                .price(product.getPrice())
                .availableQuantity(product.getAvailableQuantity())
                .status(product.getStatus())
                .productCreatedAt(product.getProductCreatedAt())
                .productUpdatedAt(product.getProductUpdatedAt())
                .build();
    }
}