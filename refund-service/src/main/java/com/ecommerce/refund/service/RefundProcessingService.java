package com.ecommerce.refund.service;

import com.ecommerce.refund.dto.event.RefundEvent;

public interface RefundProcessingService {

    void processRefund(RefundEvent refundEvent);
}
