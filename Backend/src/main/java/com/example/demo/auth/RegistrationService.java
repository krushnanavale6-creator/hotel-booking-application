package com.example.demo.auth;

import java.util.Locale;
import com.example.demo.config.S3Config;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {

    private final S3Config s3Config;

	private final AppUserRepository appUserRepository;
	private final PasswordEncoder passwordEncoder;
	
	public RegistrationService(AppUserRepository appUserRepository, PasswordEncoder passwordEncoder, S3Config s3Config) {
		this.appUserRepository = appUserRepository;
		this.passwordEncoder = passwordEncoder;
		this.s3Config = s3Config;
	}
	
	@Transactional
	public AppUser registerCustomer(String name, String email, String password) {
		
		validateRegistration(name, email, password);
		
		String normalizedEmail = email.trim().toLowerCase();
		
		if (appUserRepository.existsByEmail(normalizedEmail)) {
			throw new IllegalArgumentException("An account with this email already exists");
		}
		
		AppUser user = new AppUser(name.trim(),normalizedEmail,passwordEncoder.encode(password),AppUser.Role.CUSTOMER);
		
		return appUserRepository.save(user);
	}
	
	@Transactional
	public AppUser registerOwner(String name, String email, String password) {
		validateRegistration(name,email, password);
		
		String normalizedEmail = email.trim().toLowerCase();
		
		if(appUserRepository.existsByEmail(normalizedEmail)) {
			throw new IllegalArgumentException("An Account with this email already exists");
		}
		
		AppUser owner = new AppUser(name.trim(), normalizedEmail, passwordEncoder.encode(password), AppUser.Role.OWNER);
		owner.setOwnerStatus(AppUser.OwnerStatus.PENDING);
		return appUserRepository.save(owner);
		
	}
	private void validateRegistration(
            String name, String email, String password) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Name is required");
        }

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "Email is required");
        }

        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters");
        }

        if (name.trim().length() > 100
                || email.trim().length() > 150) {
            throw new IllegalArgumentException(
                    "Name or email exceeds the allowed length");
        }
    }
	
	@Transactional(readOnly = true)
	public AppUser login(String email, String password) {
		
		if(email == null || email.isBlank() || password == null || password.isBlank())  {
			throw new IllegalArgumentException("Email and password are required");
		}
		
		String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
		
		AppUser user = appUserRepository.findByEmail(normalizedEmail)
				.orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));
		
		if (!passwordEncoder.matches(password, user.getPassword())) {
			throw new IllegalArgumentException("Invalid email or password");
		}
		
		if (user.getRole() == AppUser.Role.OWNER
	            && user.getOwnerStatus() != AppUser.OwnerStatus.APPROVED) {
	        throw new IllegalArgumentException(
	                "Your owner account is not approved yet");
	    }

	    return user;
	}
}
