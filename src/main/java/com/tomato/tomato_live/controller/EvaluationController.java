package com.tomato.tomato_live.controller;

import com.tomato.tomato_live.entity.Rider;
import com.tomato.tomato_live.entity.User;
import com.tomato.tomato_live.enums.Role;
import com.tomato.tomato_live.repository.RiderRepository;
import com.tomato.tomato_live.repository.UserRepository;
import com.tomato.tomato_live.service.JwtService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/eval")
public class EvaluationController {

    private final UserRepository userRepository;
    private final RiderRepository riderRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Value("${evaluation.enabled:false}")
    private boolean evaluationEnabled;

    public EvaluationController(
            UserRepository userRepository,
            RiderRepository riderRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.riderRepository = riderRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @PostMapping("/actors")
    @Transactional
    public ResponseEntity<?> createActors(
            @RequestBody ActorRequest request) {

        if (!evaluationEnabled) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Evaluation endpoint is disabled"
            );
        }

        validateRequest(request);

        List<Map<String, Object>> riders = new ArrayList<>();
        List<Map<String, Object>> restaurants = new ArrayList<>();
        List<Map<String, Object>> customers = new ArrayList<>();

        // Create riders
        for (int i = 0; i < request.riders; i++) {

            User user = createUser(Role.RIDER, "Rider");
            user = userRepository.save(user);

            Rider rider = new Rider();
            rider.setUser(user);
            rider.setCapacity(request.rider_capacity);
            rider.setCurrentLoad(0);
            rider.setOnline(true);
            rider.setLatitude(request.near.lat);
            rider.setLongitude(request.near.lng);
            rider.setLastLocationAt(LocalDateTime.now());

            rider = riderRepository.save(rider);

            Map<String, Object> actor = new LinkedHashMap<>();
            actor.put("id", rider.getId());
            actor.put("token", jwtService.generateToken(user));
            actor.put("capacity", rider.getCapacity());

            riders.add(actor);
        }

        // Create restaurants
        for (int i = 0; i < request.restaurants; i++) {

            User user = createUser(Role.RESTAURANT, "Restaurant");
            user = userRepository.save(user);

            Map<String, Object> actor = new LinkedHashMap<>();
            actor.put("id", user.getId());
            actor.put("token", jwtService.generateToken(user));

            restaurants.add(actor);
        }

        // Create customers
        for (int i = 0; i < request.customers; i++) {

            User user = createUser(Role.CUSTOMER, "Customer");
            user = userRepository.save(user);

            Map<String, Object> actor = new LinkedHashMap<>();
            actor.put("id", user.getId());
            actor.put("token", jwtService.generateToken(user));

            customers.add(actor);
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("riders", riders);
        response.put("restaurants", restaurants);
        response.put("customers", customers);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    private User createUser(Role role, String prefix) {

        String uniqueId = UUID.randomUUID().toString()
                .replace("-", "");

        User user = new User();

        user.setName(prefix + "-" + uniqueId.substring(0, 8));
        user.setEmail(
                prefix.toLowerCase() + "-" + uniqueId + "@tomato-eval.test"
        );

        // Generate a valid unique Indian mobile number.
        user.setPhone("9" + String.format(
                "%09d",
                new Random().nextInt(1_000_000_000)
        ));

        user.setPassword(
                passwordEncoder.encode(UUID.randomUUID().toString())
        );

        user.setRole(role);

        return user;
    }

    private void validateRequest(ActorRequest request) {

        if (request == null || request.near == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Request and near coordinates are required"
            );
        }

        if (request.riders < 0
                || request.restaurants < 0
                || request.customers < 0
                || request.rider_capacity <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Actor counts must be non-negative and rider_capacity must be positive"
            );
        }

        if (request.riders + request.restaurants + request.customers > 500) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Maximum 500 actors per request"
            );
        }

        if (request.near.lat < -90 || request.near.lat > 90
                || request.near.lng < -180 || request.near.lng > 180
                || !Double.isFinite(request.near.lat)
                || !Double.isFinite(request.near.lng)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid coordinates"
            );
        }
    }

    public static class ActorRequest {

        public int riders;
        public int restaurants;
        public int customers;
        public int rider_capacity;
        public Near near;
    }

    public static class Near {

        public double lat;
        public double lng;
    }
}