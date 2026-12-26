package com.tomato.tomato_live.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.tomato.tomato_live.entity.Order;
import com.tomato.tomato_live.entity.Payment;
import com.tomato.tomato_live.enums.OrderStatus;
import com.tomato.tomato_live.enums.PaymentStatus;

import com.tomato.tomato_live.exception.BadRequestException;
import com.tomato.tomato_live.exception.ResourceNotFoundException;

import com.tomato.tomato_live.repository.OrderRepository;
import com.tomato.tomato_live.repository.PaymentRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final ObjectMapper objectMapper;

    @Value("${payment.webhook.secret}")
    private String webhookSecret;

    public PaymentService(
            PaymentRepository paymentRepository,
            OrderRepository orderRepository,
            ObjectMapper objectMapper) {

        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void processPaymentWebhook(String rawBody, String signatureHeader) {

        // 1. Verify webhook signature
        verifySignature(rawBody, signatureHeader);

        try {

            // 2. Parse JSON body
            JsonNode root = objectMapper.readTree(rawBody);

            String eventId = root.path("id").asText();
            String eventType = root.path("type").asText();

            JsonNode data = root.path("data");

            String orderIdString = data.path("order_id").asText();
            BigDecimal amount = new BigDecimal(
                    data.path("amount").asText()
            );

            if (eventId.isBlank() || orderIdString.isBlank()) {
                throw new BadRequestException("Invalid webhook payload");
            }

            // 3. Only process successful payment events
            if (!"payment.succeeded".equals(eventType)) {
                throw new BadRequestException("Unsupported payment event");
            }

            UUID orderId = UUID.fromString(orderIdString);

            // 4. Lock payment record to prevent concurrent processing
            Payment payment = paymentRepository.findByOrderIdForUpdate(orderId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException("Payment not found")
                    );

// 5. Check duplicate webhook event
            if (paymentRepository.existsByProviderEventId(eventId)) {
                return;
            }

            // 6. Check whether payment is already successful
            if (payment.getStatus() == PaymentStatus.SUCCESS) {
                throw new BadRequestException(
                        "Payment has already been completed"
                );
            }

            // 7. Verify payment amount
            if (payment.getAmount().compareTo(amount) != 0) {
                throw new BadRequestException("Payment amount mismatch");
            }

            Order order = payment.getOrder();

            // 8. Verify order status
            if (order.getStatus() != OrderStatus.PLACED) {
                throw new BadRequestException(
                        "Order is not eligible for payment confirmation"
                );
            }

            // 9. Update payment
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setProviderEventId(eventId);

            paymentRepository.save(payment);

            // 10. Accept order only after successful payment
            order.setStatus(OrderStatus.ACCEPTED);

            orderRepository.save(order);

        } catch (BadRequestException | ResourceNotFoundException ex) {
            throw ex;

        } catch (Exception ex) {
            throw new BadRequestException(
                    "Unable to process payment webhook"
            );
        }
    }

    private void verifySignature(String rawBody, String signatureHeader) {

        if (signatureHeader == null || signatureHeader.isBlank()) {
            throw new BadRequestException("Missing payment signature");
        }

        try {

            String timestamp = null;
            String receivedSignature = null;

            String[] parts = signatureHeader.split(",");

            for (String part : parts) {

                String[] keyValue = part.split("=", 2);

                if (keyValue.length != 2) {
                    continue;
                }

                if ("t".equals(keyValue[0])) {
                    timestamp = keyValue[1];
                }

                if ("v1".equals(keyValue[0])) {
                    receivedSignature = keyValue[1];
                }
            }

            if (timestamp == null || receivedSignature == null) {
                throw new BadRequestException("Invalid signature format");
            }

            // Reject timestamps older than 5 minutes
            long webhookTime = Long.parseLong(timestamp);

            long currentTime = Instant.now().getEpochSecond();

            if (Math.abs(currentTime - webhookTime) > 300) {
                throw new BadRequestException("Webhook timestamp expired");
            }

            // Generate expected HMAC-SHA256 signature
            String signedPayload = timestamp + "." + rawBody;

            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec secretKey = new SecretKeySpec(
                    webhookSecret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            );

            mac.init(secretKey);

            byte[] hash = mac.doFinal(
                    signedPayload.getBytes(StandardCharsets.UTF_8)
            );

            String expectedSignature = HexFormat.of().formatHex(hash);

            // Constant-time comparison
            boolean valid = MessageDigest.isEqual(
                    expectedSignature.getBytes(StandardCharsets.UTF_8),
                    receivedSignature.getBytes(StandardCharsets.UTF_8)
            );

            if (!valid) {
                throw new BadRequestException("Invalid payment signature");
            }

        } catch (BadRequestException ex) {
            throw ex;

        } catch (Exception ex) {
            throw new BadRequestException("Signature verification failed");
        }
    }
}