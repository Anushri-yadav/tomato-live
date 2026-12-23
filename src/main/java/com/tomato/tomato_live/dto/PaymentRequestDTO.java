package com.tomato.tomato_live.dto;

import com.tomato.tomato_live.enums.PaymentMethod;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public class PaymentRequestDTO {

    @NotNull(message = "Order ID is required")
    private UUID orderId;

    @NotNull(message = "Payment method is required")
    private PaymentMethod method;

    public PaymentRequestDTO() {
    }

    public PaymentRequestDTO(UUID orderId, PaymentMethod method) {
        this.orderId = orderId;
        this.method = method;
    }

    public UUID getOrderId() {
        return orderId;
    }

    public void setOrderId(UUID orderId) {
        this.orderId = orderId;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public void setMethod(PaymentMethod method) {
        this.method = method;
    }
}