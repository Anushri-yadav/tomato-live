package com.tomato.tomato_live.service;

import com.tomato.tomato_live.dto.AddressRequestDTO;
import com.tomato.tomato_live.dto.AddressResponseDTO;
import com.tomato.tomato_live.entity.Address;
import com.tomato.tomato_live.entity.User;
import com.tomato.tomato_live.exception.ResourceNotFoundException;
import com.tomato.tomato_live.repository.AddressRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AddressService {

    private final AddressRepository addressRepository;

    public AddressService(AddressRepository addressRepository) {
        this.addressRepository = addressRepository;
    }

    // Add delivery address
    @Transactional
    public AddressResponseDTO addAddress(
            AddressRequestDTO request, User customer) {

        Address address = new Address();

        address.setFullAddress(request.getFullAddress());
        address.setCity(request.getCity());
        address.setState(request.getState());
        address.setPincode(request.getPincode());
        address.setUser(customer);

        Address savedAddress = addressRepository.save(address);

        return mapToResponse(savedAddress);
    }

    // Get all addresses belonging to a customer
    @Transactional(readOnly = true)
    public List<AddressResponseDTO> getCustomerAddresses(UUID customerId) {

        return addressRepository.findAll()
                .stream()
                .filter(address ->
                        address.getUser().getId().equals(customerId))
                .map(this::mapToResponse)
                .toList();
    }

    // Get a particular address belonging to a customer
    @Transactional(readOnly = true)
    public AddressResponseDTO getAddressById(
            UUID addressId, UUID customerId) {

        Address address = addressRepository
                .findByIdAndUser_Id(addressId, customerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Delivery address not found"));

        return mapToResponse(address);
    }

    // Convert entity into response DTO
    private AddressResponseDTO mapToResponse(Address address) {

        return new AddressResponseDTO(
                address.getId(),
                address.getFullAddress(),
                address.getCity(),
                address.getState(),
                address.getPincode()
        );
    }
}