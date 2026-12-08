package com.stockpro.service;

import com.stockpro.dto.AuthDtos.*;
import com.stockpro.entity.Role;
import com.stockpro.entity.User;
import com.stockpro.entity.enums.RoleName;
import com.stockpro.exception.BusinessValidationException;
import com.stockpro.exception.ResourceNotFoundException;
import com.stockpro.repository.RoleRepository;
import com.stockpro.repository.UserRepository;
import com.stockpro.security.CustomUserDetailsService;
import com.stockpro.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );

        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getUsername());
        String token = jwtService.generateToken(userDetails, Map.of(
                "role", user.getRole().getName().name(),
                "fullName", user.getFullName()
        ));

        return AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .userId(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole().getName().name())
                .build();
    }

    @Transactional
    public AuthResponse signup(RegisterRequest request) {
        RoleName assignedRole = userRepository.count() == 0
                ? RoleName.ADMIN
                : (request.getRole() != null ? request.getRole() : RoleName.INVENTORY_STAFF);
        RegisterRequest normalized = RegisterRequest.builder()
                .username(request.getUsername().trim())
                .email(request.getEmail().trim())
                .password(request.getPassword())
                .fullName(request.getFullName().trim())
                .role(assignedRole)
                .build();
        register(normalized);
        return login(new LoginRequest(normalized.getUsername(), normalized.getPassword()));
    }

    @Transactional
    public UserSummaryDto register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new BusinessValidationException("Username already exists: " + request.getUsername());
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BusinessValidationException("Email already exists: " + request.getEmail());
        }

        RoleName targetRole = request.getRole() != null ? request.getRole() : RoleName.INVENTORY_STAFF;
        Role role = roleRepository.findByName(targetRole)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + targetRole));

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName())
                .role(role)
                .active(true)
                .build();

        User saved = userRepository.save(user);
        return toSummary(saved);
    }

    public List<UserSummaryDto> getAllUsers() {
        return userRepository.findAll().stream().map(this::toSummary).toList();
    }

    public User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        return userRepository.findByUsername(auth.getName()).orElse(null);
    }

    private UserSummaryDto toSummary(User user) {
        return UserSummaryDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole().getName().name())
                .active(user.isActive())
                .build();
    }
}
