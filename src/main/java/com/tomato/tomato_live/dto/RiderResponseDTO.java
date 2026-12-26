package com.tomato.tomato_live.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record RiderResponseDTO(
        UUID id,
        UUID userId,
        String name,
        String email,
        Integer capacity,
        Integer currentLoad,
        Boolean online,
        Double latitude,
        Double longitude,
        LocalDateTime lastLocationAt,
        Long version
) {}