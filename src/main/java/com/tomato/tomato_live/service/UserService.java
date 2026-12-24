package com.tomato.tomato_live.service;

import com.tomato.tomato_live.dto.RegisterRequestDTO;
import com.tomato.tomato_live.dto.UserResponseDTO;
import com.tomato.tomato_live.entity.User;
import com.tomato.tomato_live.enums.Role;
import com.tomato.tomato_live.exception.BadRequestException;
import com.tomato.tomato_live.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponseDTO registerUser(RegisterRequestDTO request) {

        // Check whether email is already registered
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email is already registered");
        }

        // Create new user
        User user = new User();

        user.setName(request.getName());
        user.setEmail(request.getEmail());

        // Never store plain-text passwords
        user.setPassword(
                passwordEncoder.encode(request.getPassword())
        );

        // Public registration always creates a customer
        user.setRole(Role.CUSTOMER);

        // Save user
        User savedUser = userRepository.save(user);

        // Return safe response without password
        new UserResponseDTO(
                user.getId(),
                user.getName(),
                user.getEmail(),
                null,
                user.getRole()
        );
        UserResponseDTO response = new UserResponseDTO(
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getEmail(),
                null,
                savedUser.getRole()
        );

        return response;
    }
}