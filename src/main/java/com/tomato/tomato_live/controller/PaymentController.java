package com.tomato.tomato_live.controller;

import com.tomato.tomato_live.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/webhook")
    public ResponseEntity<Void> webhook(
            @RequestBody String rawBody,
            @RequestHeader(value = "X-Payment-Signature", required = false) String signature) {
        paymentService.processPaymentWebhook(rawBody, signature);
        return ResponseEntity.ok().build();
    }
}
