package com.tomato.tomato_live.service;

import com.tomato.tomato_live.entity.Order;
import com.tomato.tomato_live.entity.User;
import com.tomato.tomato_live.enums.OrderStatus;
import com.tomato.tomato_live.exception.ResourceNotFoundException;
import com.tomato.tomato_live.repository.OrderRepository;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class TrackingService {

    private final OrderRepository orderRepository;

    public TrackingService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Async
    public void stream(UUID orderId, User requester, SseEmitter emitter) {
        try {
            for (int i = 0; i < 180; i++) {
                TrackingSnapshot snapshot = snapshot(orderId, requester);
                emitter.send(SseEmitter.event()
                        .name("order-tracking")
                        .data(snapshot));

                if (snapshot.status() == OrderStatus.DELIVERED
                        || snapshot.status() == OrderStatus.CANCELLED) {
                    emitter.complete();
                    return;
                }
                Thread.sleep(3000);
            }
            emitter.complete();
        } catch (Exception ex) {
            emitter.completeWithError(ex);
        }
    }

    @Transactional(readOnly = true)
    public TrackingSnapshot snapshot(UUID orderId, User requester) {
        Order order = orderRepository.findWithTrackingById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (!order.getCustomer().getId().equals(requester.getId())
                && requester.getRole() != com.tomato.tomato_live.enums.Role.ADMIN) {
            throw new IllegalArgumentException("You cannot track this order");
        }

        var rider = order.getAssignedRider();
        return new TrackingSnapshot(
                order.getId(),
                order.getStatus(),
                rider == null ? null : rider.getId(),
                rider == null ? null : rider.getLatitude(),
                rider == null ? null : rider.getLongitude(),
                rider == null ? null : rider.getLastLocationAt(),
                LocalDateTime.now());
    }

    public record TrackingSnapshot(
            UUID orderId,
            OrderStatus status,
            UUID riderId,
            Double riderLatitude,
            Double riderLongitude,
            LocalDateTime riderLocationUpdatedAt,
            LocalDateTime serverTime) {}
}
