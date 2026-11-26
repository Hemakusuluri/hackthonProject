package com.starlightstays.user.service;

import com.starlightstays.user.dto.*;
import com.starlightstays.user.entity.Role;
import com.starlightstays.user.entity.User;
import com.starlightstays.user.exception.BadRequestException;
import com.starlightstays.user.exception.DuplicateResourceException;
import com.starlightstays.user.exception.ResourceNotFoundException;
import com.starlightstays.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, AuthService authService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
    }

    public UserResponse getMe(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        return authService.mapToUserResponse(user);
    }

    @Transactional
    public UserResponse updateMe(Long userId, UpdateUserRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        user.setFullName(request.getFullName().trim());
        user.setPhone(request.getPhone().trim());
        User updated = userRepository.save(user);

        log.info("User {} updated profile", userId);
        return authService.mapToUserResponse(updated);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        log.info("User {} changed password successfully", userId);
    }

    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .map(authService::mapToUserResponse)
                .collect(Collectors.toList());
    }

    public UserResponse getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        return authService.mapToUserResponse(user);
    }

    @Transactional
    public UserResponse updateUserRole(Long id, Role role) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        user.setRole(role);
        User updated = userRepository.save(user);
        log.info("Updated role for user {} to {}", id, role);
        return authService.mapToUserResponse(updated);
    }

    @Transactional
    public UserResponse updateUserEnabled(Long id, boolean enabled) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        user.setEnabled(enabled);
        User updated = userRepository.save(user);
        log.info("Updated enabled status for user {} to {}", id, enabled);
        return authService.mapToUserResponse(updated);
    }

    @Transactional
    public UserResponse createPropertyManager(CreateManagerRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already exists: " + request.getEmail());
        }

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(request.getEmail().trim().toLowerCase());
        user.setPhone(request.getPhone().trim());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.PROPERTY_MANAGER);
        user.setPropertyId(request.getPropertyId());
        user.setEnabled(true);
        user.setFailedAttempts(0);
        user.setCreatedAt(LocalDateTime.now());

        User saved = userRepository.save(user);
        log.info("Created PROPERTY_MANAGER for propertyId {}: {}", request.getPropertyId(), saved.getEmail());
        return authService.mapToUserResponse(saved);
    }
}
