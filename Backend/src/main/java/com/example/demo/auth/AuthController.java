package com.example.demo.auth;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthController(AppUserRepository users, PasswordEncoder passwordEncoder,
                          AuthenticationManager authenticationManager, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    public record RegisterRequest(String name, String email, String password) {}
    public record LoginRequest(String email, String password) {}
    public record AuthResponse(String token, String tokenType, long expiresInSeconds, UserResponse user) {}
    public record UserResponse(Long id, String name, String email, String role) {}

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        if (request.name() == null || request.name().isBlank()
                || request.email() == null || request.email().isBlank()
                || request.password() == null || request.password().length() < 8) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Name and email are required; password must contain at least 8 characters"));
        }

        String email = request.email().trim().toLowerCase();
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            return ResponseEntity.badRequest().body(Map.of("error", "Enter a valid email address"));
        }
        if (users.existsByEmailIgnoreCase(email)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "An account with this email already exists"));
        }

        AppUser saved = users.save(new AppUser(
                request.name().trim(), email, passwordEncoder.encode(request.password()), "USER"));
        UserDetails principal = org.springframework.security.core.userdetails.User
                .withUsername(saved.getEmail()).password(saved.getPassword()).roles(saved.getRole()).build();

        return ResponseEntity.status(HttpStatus.CREATED).body(new AuthResponse(
                jwtService.generateToken(principal), "Bearer", 1800,
                new UserResponse(saved.getId(), saved.getName(), saved.getEmail(), saved.getRole())));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        if (request.email() == null || request.password() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email and password are required"));
        }
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email().trim().toLowerCase(), request.password()));
            UserDetails principal = (UserDetails) authentication.getPrincipal();
            AppUser user = users.findByEmailIgnoreCase(principal.getUsername()).orElseThrow();
            return ResponseEntity.ok(new AuthResponse(
                    jwtService.generateToken(principal), "Bearer", 1800,
                    new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole())));
        } catch (org.springframework.security.core.AuthenticationException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid email or password"));
        }
    }
}
