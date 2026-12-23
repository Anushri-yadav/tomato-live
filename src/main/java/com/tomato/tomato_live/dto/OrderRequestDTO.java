package com.tomato.tomato_live.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public class OrderRequestDTO {

    @NotNull(message = "Delivery address ID is required")
    private UUID deliveryAddressId;

    public OrderRequestDTO() {
    }

    public OrderRequestDTO(UUID deliveryAddressId) {
        this.deliveryAddressId = deliveryAddressId;
    }

    public UUID getDeliveryAddressId() {
        return deliveryAddressId;
    }

    public void setDeliveryAddressId(UUID deliveryAddressId) {
        this.deliveryAddressId = deliveryAddressId;
    }
}