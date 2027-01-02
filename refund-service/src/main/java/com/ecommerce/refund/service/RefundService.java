package com.ecommerce.refund.service;

import com.ecommerce.refund.dto.request.RefundRequest;
import com.ecommerce.refund.dto.response.RefundResponse;

import java.util.List;

public interface RefundService {

    RefundResponse initiateRefund(RefundRequest request);

    RefundResponse getRefundById(Long refundId);

    List<RefundResponse> getRefundsByOrderId(Long orderId);
}
