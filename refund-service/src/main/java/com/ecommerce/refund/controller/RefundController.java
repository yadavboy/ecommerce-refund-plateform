package com.ecommerce.refund.controller;

import com.ecommerce.refund.dto.request.RefundRequest;
import com.ecommerce.refund.dto.response.RefundResponse;
import com.ecommerce.refund.service.RefundService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/refunds")
public class RefundController {

    private final RefundService refundService;

    public RefundController(RefundService refundService) {
        this.refundService = refundService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RefundResponse initiateRefund(
            @Valid @RequestBody RefundRequest request) {

        return refundService.initiateRefund(request);
    }

    @GetMapping("/{refundId}")
    public RefundResponse getRefund(@PathVariable Long refundId) {
        return refundService.getRefundById(refundId);
    }

    @GetMapping("/order/{orderId}")
    public List<RefundResponse> getRefundsByOrder(
            @PathVariable Long orderId) {

        return refundService.getRefundsByOrderId(orderId);
    }
}
