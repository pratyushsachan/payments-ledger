package com.yourname.ledger.auth;

import com.yourname.ledger.auth.dto.AuthResponse;
import com.yourname.ledger.auth.dto.LoginRequest;
import com.yourname.ledger.auth.dto.RegisterRequest;
import com.yourname.ledger.user.Role;
import com.yourname.ledger.user.User;
import com.yourname.ledger.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthResponse register(RegisterRequest req) {
        if (userRepository.existsByUsername(req.username())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "username already taken");
        }
        User user = new User(
                UUID.randomUUID(),
                req.username(),
                passwordEncoder.encode(req.password()),
                Role.USER
        );
        userRepository.save(user);
        String token = jwtService.issue(user);
        return new AuthResponse(token, user.getUsername(), user.getRole().name());
    }

    public AuthResponse login(LoginRequest req) {
        User user = userRepository.findByUsername(req.username())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "invalid credentials"));
        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "invalid credentials");
        }
        String token = jwtService.issue(user);
        return new AuthResponse(token, user.getUsername(), user.getRole().name());
    }
}