
package com.example.demo.auth;

import com.example.demo.auth.dto.LoginRequest;
import com.example.demo.auth.dto.RegisterRequest;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final RegistrationService registrationService;
    private final AuthenticationManager authenticationManager;
    private final AppUserRepository appUserRepository;
    private final JwtService jwtService;

    public AuthController(RegistrationService registrationService, AuthenticationManager authenticationManager, AppUserRepository appUserRepository, JwtService jwtService) {
        this.registrationService = registrationService;
        this.authenticationManager = authenticationManager;
        this.appUserRepository = appUserRepository;
        this.jwtService = jwtService;
    }

    @PostMapping("/auth/register")
    public ResponseEntity<?> registerCustomer(
            @RequestBody RegisterRequest request) {

        try {
            AppUser user = registrationService.registerCustomer(
                    request.getName(),
                    request.getEmail(),
                    request.getPassword()
            );

            return ResponseEntity.status(HttpStatus.CREATED).body(
                    Map.of(
                            "message", "Customer registered successfully",
                            "id", user.getId(),
                            "email", user.getEmail(),
                            "role", user.getRole().name()
                    )
            );

        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", exception.getMessage())
            );
        }
    }

    @PostMapping("/owner/auth/register")
    public ResponseEntity<?> registerOwner(
            @RequestBody RegisterRequest request) {

        try {
            AppUser owner = registrationService.registerOwner(
                    request.getName(),
                    request.getEmail(),
                    request.getPassword()
            );

            return ResponseEntity.status(HttpStatus.CREATED).body(
                    Map.of(
                            "message",
                            "Owner application submitted for approval",
                            "id", owner.getId(),
                            "email", owner.getEmail(),
                            "role", owner.getRole().name(),
                            "ownerStatus",
                            owner.getOwnerStatus().name()
                    )
            );

        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", exception.getMessage())
            );
        }
    }
    
    @PostMapping("/auth/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
    	try {
    		Authentication authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));
    		
    		AppUser user = appUserRepository.findByEmail(request.getEmail())
    				.orElseThrow(() -> new IllegalArgumentException("User not found"));
    		String token = jwtService.generateToken(user);
    		
    		// Optional: Block unapproved owners if needed
            if (user.getRole() == AppUser.Role.OWNER && user.getOwnerStatus() != AppUser.OwnerStatus.APPROVED) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
                        Map.of("message", "Owner account is not approved yet")
                );
            }
            return ResponseEntity.ok(
                    Map.of(
                            "message", "Login successful",
                            "id", user.getId(),
                            "email", user.getEmail(),
                            "role", user.getRole().name()
                             ,"token", token
                    )
            );

    	}catch (BadCredentialsException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of("message", "Invalid email or password")
            );
        }
    }
}
