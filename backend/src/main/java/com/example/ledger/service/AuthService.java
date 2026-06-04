package com.example.ledger.service;

import com.example.ledger.dto.AuthRequest;
import com.example.ledger.dto.AuthResponse;
import com.example.ledger.dto.RegisterRequest;
import com.example.ledger.entity.AppUser;
import com.example.ledger.entity.Role;
import com.example.ledger.entity.Wallet;
import com.example.ledger.exception.BadRequestException;
import com.example.ledger.exception.ResourceNotFoundException;
import com.example.ledger.repository.UserRepository;
import com.example.ledger.security.JwtService;
import com.example.ledger.security.UserPrincipal;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new BadRequestException("Username is already registered");
        }
        AppUser user = new AppUser(request.username(), passwordEncoder.encode(request.password()), Role.USER);
        user.attachWallet(new Wallet(false));
        AppUser saved = userRepository.save(user);
        UserPrincipal principal = new UserPrincipal(saved);
        return response(saved, jwtService.generateToken(principal));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(AuthRequest request) {
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        AppUser user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        UserPrincipal principal = new UserPrincipal(user);
        return response(user, jwtService.generateToken(principal));
    }

    private AuthResponse response(AppUser user, String token) {
        return new AuthResponse(
                token,
                user.getId(),
                user.getUsername(),
                user.getRole().name(),
                user.getWallet().getId()
        );
    }
}
