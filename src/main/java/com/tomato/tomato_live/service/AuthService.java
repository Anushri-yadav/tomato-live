package com.tomato.tomato_live.service;

import com.tomato.tomato_live.dto.AuthResponseDTO;
import com.tomato.tomato_live.dto.LoginRequestDTO;
import com.tomato.tomato_live.dto.RegisterRequestDTO;
import com.tomato.tomato_live.dto.UserResponseDTO;
import com.tomato.tomato_live.entity.User;
import com.tomato.tomato_live.exception.BadRequestException;
import com.tomato.tomato_live.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserService userService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserService userService,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.userService = userService;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponseDTO register(RegisterRequestDTO request) {

        // Register customer
        UserResponseDTO registeredUser =
                userService.registerUser(request);

        // Fetch saved user
        User user = userRepository.findByEmail(registeredUser.getEmail())
                .orElseThrow(() ->
                        new BadRequestException("User registration failed"));

        // Generate JWT
        String token = jwtService.generateToken(user);

        return new AuthResponseDTO(token, registeredUser);
    }

    @Transactional(readOnly = true)
    public AuthResponseDTO login(LoginRequestDTO request) {

        // Find user by email
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new BadRequestException("Invalid email or password"));

        // Verify password
        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPassword())) {

            throw new BadRequestException(
                    "Invalid email or password");
        }

        // Generate JWT
        String token = jwtService.generateToken(user);

        // Prepare safe response
        UserResponseDTO userResponse = new UserResponseDTO(
                user.getId(),
                user.getName(),
                user.getEmail(),
                null,
                user.getRole()
        );


        return new AuthResponseDTO(token, userResponse);
    }

    @Transactional(readOnly = true)
    public UserResponseDTO getCurrentUser(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new BadRequestException("User not found"));

        return new UserResponseDTO(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole()
        );
    }
}