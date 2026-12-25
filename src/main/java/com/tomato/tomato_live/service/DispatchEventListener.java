package com.tomato.tomato_live.service;

import com.tomato.tomato_live.event.OrderReadyEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class DispatchEventListener {

    private static final Logger log = LoggerFactory.getLogger(DispatchEventListener.class);
    private final DispatchService dispatchService;

    public DispatchEventListener(DispatchService dispatchService) {
        this.dispatchService = dispatchService;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderReady(OrderReadyEvent event) {
        try {
            dispatchService.dispatchOrder(
                    event.orderId(),
                    event.pickupLatitude(),
                    event.pickupLongitude());
        } catch (RuntimeException ex) {
            // The scheduled retry/expiry flow and operational logs can handle
            // orders for which no rider is currently available.
            log.warn("Dispatch attempt failed for order {}: {}",
                    event.orderId(), ex.getMessage());
        }
    }
}
