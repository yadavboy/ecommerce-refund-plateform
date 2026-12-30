package com.ecommerce.order.client;

import com.ecommerce.order.dto.ProductClientResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(
        name = "product-service",
        url = "${services.product.url}"
)
public interface ProductServiceClient {

    /** Retrieves product information from Product Service. */
    @GetMapping("/api/products/{productId}")
    ProductClientResponse getProduct(
            @PathVariable("productId") Long productId);

    /** Checks whether the requested product quantity is available. */
    @GetMapping("/api/products/{productId}/availability")
    Boolean checkAvailability(
            @PathVariable("productId") Long productId,
            @RequestParam("quantity") Integer quantity);
}