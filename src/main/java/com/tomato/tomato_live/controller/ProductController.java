package com.tomato.tomato_live.controller;

import com.tomato.tomato_live.dto.ProductRequestDTO;
import com.tomato.tomato_live.dto.ProductResponseDTO;
import com.tomato.tomato_live.entity.User;
import com.tomato.tomato_live.repository.UserRepository;
import com.tomato.tomato_live.service.ProductService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;
    private final UserRepository userRepository;

    public ProductController(
            ProductService productService,
            UserRepository userRepository) {
        this.productService = productService;
        this.userRepository = userRepository;
    }

    // Create product
    @PostMapping
    public ResponseEntity<ProductResponseDTO> createProduct(
            @Valid @RequestBody ProductRequestDTO request,
            Authentication authentication) {

        User seller = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException("Authenticated user not found"));

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(productService.createProduct(request, seller));
    }

    // Get all available products
    @GetMapping
    public ResponseEntity<List<ProductResponseDTO>> getAllProducts() {
        return ResponseEntity.ok(
                productService.getAvailableProducts()
        );
    }

    // Get product by ID
    @GetMapping("/{productId}")
    public ResponseEntity<ProductResponseDTO> getProductById(
            @PathVariable UUID productId) {

        return ResponseEntity.ok(
                productService.getProductById(productId)
        );
    }
    // Update product
    @PutMapping("/{productId}")
    public ResponseEntity<ProductResponseDTO> updateProduct(
            @PathVariable UUID productId,
            @Valid @RequestBody ProductRequestDTO request,
            Authentication authentication) {

        User seller = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException("Authenticated user not found"));

        return ResponseEntity.ok(
                productService.updateProduct(productId, request, seller)
        );
    }

}