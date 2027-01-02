package com.ecommerce.refund.gateway;

import com.ecommerce.refund.dto.event.RefundEvent;

public interface RefundGateway {

    boolean processRefund(RefundEvent refundEvent);
}
