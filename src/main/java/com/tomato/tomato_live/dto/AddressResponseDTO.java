package com.tomato.tomato_live.dto;

import java.util.UUID;

public class AddressResponseDTO {

    private UUID id;
    private String fullAddress;
    private String city;
    private String state;
    private String pincode;

    public AddressResponseDTO() {
    }

    public AddressResponseDTO(UUID id, String fullAddress,
                              String city, String state, String pincode) {
        this.id = id;
        this.fullAddress = fullAddress;
        this.city = city;
        this.state = state;
        this.pincode = pincode;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getFullAddress() {
        return fullAddress;
    }

    public void setFullAddress(String fullAddress) {
        this.fullAddress = fullAddress;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getPincode() {
        return pincode;
    }

    public void setPincode(String pincode) {
        this.pincode = pincode;
    }
}