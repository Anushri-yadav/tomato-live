package com.tomato.tomato_live.service;

import com.tomato.tomato_live.entity.Order;
import com.tomato.tomato_live.enums.OrderStatus;
import com.tomato.tomato_live.repository.OrderRepository;
import com.tomato.tomato_live.event.OrderReadyEvent;
import org.springframework.context.ApplicationEventPublisher;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class OrderStatusService {

    private final OrderRepository orderRepository;
    private final ApplicationEventPublisher eventPublisher;

    public OrderStatusService(
            OrderRepository orderRepository,
            ApplicationEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public Order updateOrderStatus(
            UUID orderId,
            OrderStatus newStatus) {

        if (newStatus == null) {
            throw new IllegalArgumentException(
                    "Order status is required");
        }

        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() ->
                        new RuntimeException("Order not found"));

        OrderStatus currentStatus = order.getStatus();

        if (!isValidTransition(currentStatus, newStatus)) {
            throw new IllegalStateException(
                    "Invalid order status transition: "
                            + currentStatus + " -> " + newStatus);
        }

        order.setStatus(newStatus);
        Order saved = orderRepository.save(order);

        if (newStatus == OrderStatus.READY) {
            eventPublisher.publishEvent(new OrderReadyEvent(
                    saved.getId(),
                    saved.getPickupLatitude(),
                    saved.getPickupLongitude()));
        }

        return saved;
    }


    @Transactional
    public Order updateRiderOrderStatus(UUID orderId, UUID riderId, OrderStatus next) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        if (order.getAssignedRider() == null
                || !order.getAssignedRider().getId().equals(riderId)) {
            throw new IllegalStateException("Order is not assigned to this rider");
        }

        OrderStatus expected = order.getStatus() == OrderStatus.ASSIGNED
                ? OrderStatus.PICKED_UP
                : order.getStatus() == OrderStatus.PICKED_UP
                ? OrderStatus.DELIVERED : null;

        if (expected == null || next != expected) {
            throw new IllegalStateException("Invalid rider order status transition");
        }

        order.setStatus(next);
        if (next == OrderStatus.DELIVERED) {
            // Release the rider's occupied capacity after delivery.
            var rider = order.getAssignedRider();
            if (rider.getCurrentLoad() != null && rider.getCurrentLoad() > 0) {
                rider.setCurrentLoad(rider.getCurrentLoad() - 1);
            }
        }
        return orderRepository.save(order);
    }

    private boolean isValidTransition(
            OrderStatus current,
            OrderStatus next) {

        if (current == null || next == null) {
            return false;
        }

        if (next == OrderStatus.CANCELLED) {
            return current != OrderStatus.DELIVERED
                    && current != OrderStatus.CANCELLED;
        }

        return switch (current) {
            case PLACED -> next == OrderStatus.ACCEPTED;
            case ACCEPTED -> next == OrderStatus.READY;
            case READY -> next == OrderStatus.ASSIGNED;
            case ASSIGNED -> next == OrderStatus.PICKED_UP;
            case PICKED_UP -> next == OrderStatus.DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }
}