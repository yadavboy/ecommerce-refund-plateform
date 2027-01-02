package com.ecommerce.refund.gateway;

import com.ecommerce.refund.dto.event.RefundEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class SimulatedRefundGateway implements RefundGateway {

    private static final Logger log =
            LoggerFactory.getLogger(SimulatedRefundGateway.class);

    @Value("${refund.gateway.simulate-success:true}")
    private boolean simulateSuccess;

    @Override
    public boolean processRefund(RefundEvent refundEvent) {

        log.info(
                "Processing simulated refund. RefundId: {}, Amount: {}",
                refundEvent.refundId(),
                refundEvent.refundAmount()
        );

        // Simulate an external gateway call.
        return simulateSuccess;
    }
}
