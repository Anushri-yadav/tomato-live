package com.tomato.tomato_live.service;

import com.tomato.tomato_live.entity.Order;
import com.tomato.tomato_live.enums.OrderStatus;
import com.tomato.tomato_live.repository.OrderRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class OrderStatusService {

    private final OrderRepository orderRepository;

    public OrderStatusService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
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
            case PLACED -> next == OrderStatus.READY;
            case ACCEPTED -> next == OrderStatus.READY;
            case READY -> next == OrderStatus.PICKED_UP;
            case PICKED_UP -> next == OrderStatus.DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }
}