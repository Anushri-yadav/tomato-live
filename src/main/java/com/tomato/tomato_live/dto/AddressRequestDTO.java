package com.tomato.tomato_live.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class AddressRequestDTO {

    @NotBlank(message = "Full address is required")
    @Size(max = 255, message = "Address cannot exceed 255 characters")
    private String fullAddress;

    @NotBlank(message = "City is required")
    @Size(max = 100, message = "City cannot exceed 100 characters")
    private String city;

    @NotBlank(message = "State is required")
    @Size(max = 100, message = "State cannot exceed 100 characters")
    private String state;

    @NotBlank(message = "Pincode is required")
    @Pattern(regexp = "^[1-9][0-9]{5}$",
            message = "Enter a valid 6-digit Indian pincode")
    private String pincode;


    // No-argument constructor
    public AddressRequestDTO() {
    }


    // Parameterized constructor
    public AddressRequestDTO(String fullAddress, String city,
                             String state, String pincode) {

        this.fullAddress = fullAddress;
        this.city = city;
        this.state = state;
        this.pincode = pincode;
    }


    // Getters and Setters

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