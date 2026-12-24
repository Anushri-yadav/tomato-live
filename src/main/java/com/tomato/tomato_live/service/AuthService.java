package com.tomato.tomato_live.service;

import com.tomato.tomato_live.dto.AuthResponseDTO;
import com.tomato.tomato_live.dto.LoginRequestDTO;
import com.tomato.tomato_live.dto.RegisterRequestDTO;
import com.tomato.tomato_live.dto.UserResponseDTO;
import com.tomato.tomato_live.entity.User;
import com.tomato.tomato_live.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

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

    // Customer registration
    public AuthResponseDTO register(RegisterRequestDTO request) {

        UserResponseDTO registeredUser =
                userService.registerUser(request);

        User user = userRepository.findByEmail(
                registeredUser.getEmail()
        ).orElseThrow(() ->
                new RuntimeException("Registered user not found")
        );

        String token = jwtService.generateToken(user);

        return new AuthResponseDTO(token, registeredUser);
    }

    // Customer login
    public AuthResponseDTO login(LoginRequestDTO request) {

        User user = userRepository.findByEmail(
                request.getEmail()
        ).orElseThrow(() ->
                new RuntimeException("Invalid email or password")
        );

        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPassword())) {

            throw new RuntimeException("Invalid email or password");
        }

        String token = jwtService.generateToken(user);

        UserResponseDTO userResponse = new UserResponseDTO(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole()
        );

        return new AuthResponseDTO(token, userResponse);
    }
}