package com.tomato.tomato_live.service;

import com.tomato.tomato_live.dto.RegisterRequestDTO;
import com.tomato.tomato_live.dto.UserResponseDTO;
import com.tomato.tomato_live.entity.User;
import com.tomato.tomato_live.enums.Role;
import com.tomato.tomato_live.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    // Constructor injection
    public UserService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // User registration
    public UserResponseDTO registerUser(RegisterRequestDTO request) {

        // Check whether email already exists
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already registered");
        }

        // Create new user
        User user = new User();

        user.setName(request.getName());
        user.setEmail(request.getEmail());

        // Encrypt password before saving
        user.setPassword(passwordEncoder.encode(request.getPassword()));

        // Assign default role
        user.setRole(Role.CUSTOMER);

        // Save user in database
        User savedUser = userRepository.save(user);

        // Convert entity into response DTO
        return new UserResponseDTO(
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getEmail(),
                savedUser.getPhone(),
                savedUser.getRole()
        );
    }
}