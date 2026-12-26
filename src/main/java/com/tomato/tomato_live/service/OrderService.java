package com.tomato.tomato_live.service;

import com.tomato.tomato_live.dto.OrderItemRequestDTO;
import com.tomato.tomato_live.dto.OrderRequestDTO;
import com.tomato.tomato_live.dto.OrderResponseDTO;

import com.tomato.tomato_live.entity.Address;
import com.tomato.tomato_live.entity.Order;
import com.tomato.tomato_live.entity.OrderItem;
import com.tomato.tomato_live.entity.Payment;
import com.tomato.tomato_live.entity.Product;
import com.tomato.tomato_live.entity.User;

import com.tomato.tomato_live.enums.OrderStatus;
import com.tomato.tomato_live.enums.PaymentMethod;
import com.tomato.tomato_live.enums.PaymentStatus;
import com.tomato.tomato_live.enums.Role;

import com.tomato.tomato_live.exception.BadRequestException;
import com.tomato.tomato_live.exception.ResourceNotFoundException;

import com.tomato.tomato_live.repository.AddressRepository;
import com.tomato.tomato_live.repository.OrderItemRepository;
import com.tomato.tomato_live.repository.OrderRepository;
import com.tomato.tomato_live.repository.PaymentRepository;
import com.tomato.tomato_live.repository.ProductRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final AddressRepository addressRepository;
    private final PaymentRepository paymentRepository;

    public OrderService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            ProductRepository productRepository,
            AddressRepository addressRepository,
            PaymentRepository paymentRepository) {

        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productRepository = productRepository;
        this.addressRepository = addressRepository;
        this.paymentRepository = paymentRepository;
    }

    // Create order with idempotency protection
    @Transactional
    public OrderResponseDTO createOrder(
            OrderRequestDTO request,
            User customer,
            String idempotencyKey) {

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new BadRequestException("Idempotency-Key is required");
        }

        if (idempotencyKey.length() > 100) {
            throw new BadRequestException("Idempotency-Key is too long");
        }

        // Return existing order if request was already processed
        var existingOrder = orderRepository
                .findByCustomer_IdAndIdempotencyKey(
                        customer.getId(), idempotencyKey);

        if (existingOrder.isPresent()) {
            return mapToResponse(existingOrder.get());
        }

        // Validate delivery address ownership
        Address address = addressRepository
                .findByIdAndUser_Id(
                        request.getDeliveryAddressId(),
                        customer.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Delivery address not found"));

        BigDecimal totalAmount = BigDecimal.ZERO;

        List<OrderItem> orderItems = new ArrayList<>();

        Set<UUID> processedProductIds = new HashSet<>();

        Order order = new Order();
        order.setCustomer(customer);
        order.setDeliveryAddress(address);
        order.setStatus(OrderStatus.PLACED);
        order.setIdempotencyKey(idempotencyKey);
        order.setPickupLatitude(request.getPickupLatitude());
        order.setPickupLongitude(request.getPickupLongitude());

        // Process products
        for (OrderItemRequestDTO itemRequest : request.getItems()) {

            if (!processedProductIds.add(itemRequest.getProductId())) {
                throw new BadRequestException(
                        "Duplicate products are not allowed");
            }

            Product product = productRepository
                    .findByIdWithLock(itemRequest.getProductId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Product not found"));

            int quantity = itemRequest.getQuantity();

            if (quantity <= 0) {
                throw new BadRequestException(
                        "Quantity must be greater than zero");
            }

            if (!Boolean.TRUE.equals(product.getAvailable())) {
                throw new BadRequestException(
                        "Product is unavailable: " + product.getName());
            }

            if (product.getStock() < quantity) {
                throw new BadRequestException(
                        "Insufficient stock: " + product.getName());
            }

            // Calculate item price
            BigDecimal price = product.getPrice();

            BigDecimal subtotal = price.multiply(
                    BigDecimal.valueOf(quantity));

            OrderItem orderItem = new OrderItem();

            orderItem.setOrder(order);
            orderItem.setProduct(product);
            orderItem.setQuantity(quantity);
            orderItem.setPriceAtPurchase(price);
            orderItem.setSubtotal(subtotal);

            orderItems.add(orderItem);

            totalAmount = totalAmount.add(subtotal);

            // Reduce stock
            product.setStock(product.getStock() - quantity);

            if (product.getStock() == 0) {
                product.setAvailable(false);
            }
        }

        order.setTotalAmount(totalAmount);

        // Save order
        Order savedOrder = orderRepository.save(order);

        // Save order items
        orderItemRepository.saveAll(orderItems);

        // Create pending payment
        Payment payment = new Payment();

        payment.setOrder(savedOrder);
        payment.setAmount(totalAmount);
        payment.setStatus(PaymentStatus.PENDING);
        payment.setMethod(PaymentMethod.UPI);

        paymentRepository.save(payment);

        return mapToResponse(savedOrder);
    }

    // Get order by ID
    @Transactional(readOnly = true)
    public OrderResponseDTO getOrderById(
            UUID orderId,
            User customer) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found"));

        if (!order.getCustomer().getId().equals(customer.getId())
                && customer.getRole() != Role.ADMIN) {

            throw new AccessDeniedException(
                    "You cannot access this order");
        }

        return mapToResponse(order);
    }

    // Convert entity into response DTO
    private OrderResponseDTO mapToResponse(Order order) {

        return new OrderResponseDTO(
                order.getId(),
                order.getCustomer().getId(),
                order.getDeliveryAddress().getId(),
                order.getTotalAmount(),
                order.getStatus(),
                order.getCreatedAt()
        );
    }
}