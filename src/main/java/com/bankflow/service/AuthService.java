package com.bankflow.service;

import com.bankflow.dto.BankFlowDTOs.*;
import com.bankflow.entity.User;
import com.bankflow.exception.*;
import com.bankflow.repository.UserRepository;
import com.bankflow.security.JwtUtils;
import org.springframework.security.authentication.*;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * AuthService handles:
 * - User registration with BCrypt password hashing
 * - Login with JWT token generation
 * - UserDetailsService implementation for Spring Security
 */
@Service
public class AuthService implements UserDetailsService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final AuthenticationManager authenticationManager;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtUtils jwtUtils,
                       AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
        this.authenticationManager = authenticationManager;
    }

    // ── Register ──────────────────────────────────────────────────────────

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // Check for duplicates
        if (userRepository.existsByUsername(request.username())) {
            throw new DuplicateResourceException("Email already registered: " + request.username());
        }
        if (userRepository.existsByPhone(request.phone())) {
            throw new DuplicateResourceException("Phone already registered: " + request.phone());
        }

        User user = User.builder()
            .username(request.username())
            .password(passwordEncoder.encode(request.password()))  // ✅ BCrypt hash
            .fullName(request.fullName())
            .phone(request.phone())
            .role(User.Role.CUSTOMER)      // New users are always CUSTOMER
            .build();

        userRepository.save(user);

        // Auto-login after registration → generate token
        UserDetails userDetails = loadUserByUsername(user.getUsername());
        String token = jwtUtils.generateToken(userDetails);
        return AuthResponse.of(token, user);
    }

    // ── Login ─────────────────────────────────────────────────────────────

    public AuthResponse login(LoginRequest request) {
        // Spring Security handles password verification
        authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.username(), request.password())
        );

        User user = userRepository.findByUsername(request.username())
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        UserDetails userDetails = loadUserByUsername(user.getUsername());
        String token = jwtUtils.generateToken(userDetails);
        return AuthResponse.of(token, user);
    }

    // ── UserDetailsService ────────────────────────────────────────────────

    /**
     * ✅ Spring Security calls this to load user from DB during authentication.
     * We map our User entity to Spring's UserDetails interface.
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));

        return new org.springframework.security.core.userdetails.User(
            user.getUsername(),
            user.getPassword(),
            List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
        );
    }
}
