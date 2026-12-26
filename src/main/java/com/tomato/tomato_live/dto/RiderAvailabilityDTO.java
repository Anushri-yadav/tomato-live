package com.tomato.tomato_live.dto;

import jakarta.validation.constraints.NotNull;

public class RiderAvailabilityDTO {

    @NotNull(message = "Online status is required")
    private Boolean online;

    public RiderAvailabilityDTO() {}

    public Boolean getOnline() {
        return online;
    }

    public void setOnline(Boolean online) {
        this.online = online;
    }
}