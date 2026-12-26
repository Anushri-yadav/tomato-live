package com.tomato.tomato_live.controller;

import com.tomato.tomato_live.dto.AddressRequestDTO;
import com.tomato.tomato_live.dto.AddressResponseDTO;
import com.tomato.tomato_live.entity.User;
import com.tomato.tomato_live.exception.ResourceNotFoundException;
import com.tomato.tomato_live.repository.UserRepository;
import com.tomato.tomato_live.service.AddressService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/addresses")
public class AddressController {

    private final AddressService addressService;
    private final UserRepository userRepository;

    public AddressController(
            AddressService addressService,
            UserRepository userRepository) {
        this.addressService = addressService;
        this.userRepository = userRepository;
    }

    @PostMapping
    public ResponseEntity<AddressResponseDTO> addAddress(
            @Valid @RequestBody AddressRequestDTO request,
            @AuthenticationPrincipal UserDetails userDetails) {

        User customer = userRepository
                .findByEmail(userDetails.getUsername())
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(addressService.addAddress(request, customer));
    }

    @GetMapping
    public ResponseEntity<List<AddressResponseDTO>> getAddresses(
            @AuthenticationPrincipal UserDetails userDetails) {

        User customer = userRepository
                .findByEmail(userDetails.getUsername())
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        return ResponseEntity.ok(
                addressService.getCustomerAddresses(customer.getId()));
    }
}