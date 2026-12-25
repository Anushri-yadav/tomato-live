package com.tomato.tomato_live.event;

import java.util.UUID;

public record OrderReadyEvent(UUID orderId, Double pickupLatitude, Double pickupLongitude) {}
