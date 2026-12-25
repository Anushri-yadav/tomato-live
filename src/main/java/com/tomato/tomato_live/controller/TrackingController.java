package com.tomato.tomato_live.controller;

import com.tomato.tomato_live.entity.User;
import com.tomato.tomato_live.exception.ResourceNotFoundException;
import com.tomato.tomato_live.repository.UserRepository;
import com.tomato.tomato_live.service.TrackingService;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
public class TrackingController {

    private final TrackingService trackingService;
    private final UserRepository userRepository;

    public TrackingController(
            TrackingService trackingService,
            UserRepository userRepository) {
        this.trackingService = trackingService;
        this.userRepository = userRepository;
    }

    @GetMapping(value = "/{id}/track", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter track(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails principal) {
        User user = userRepository.findByEmail(principal.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        SseEmitter emitter = new SseEmitter(600_000L);
        trackingService.stream(id, user, emitter);
        return emitter;
    }
}
