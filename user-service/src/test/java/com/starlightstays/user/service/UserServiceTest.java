package com.starlightstays.user.service;

import com.starlightstays.user.dto.*;
import com.starlightstays.user.entity.Role;
import com.starlightstays.user.entity.User;
import com.starlightstays.user.exception.BadRequestException;
import com.starlightstays.user.exception.ResourceNotFoundException;
import com.starlightstays.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthService authService;

    @InjectMocks
    private UserService userService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = new User();
        sampleUser.setId(1L);
        sampleUser.setFullName("John Doe");
        sampleUser.setEmail("john@example.com");
        sampleUser.setPhone("+1234567890");
        sampleUser.setPasswordHash("encoded_old_pwd");
        sampleUser.setRole(Role.USER);
        sampleUser.setEnabled(true);
        sampleUser.setCreatedAt(LocalDateTime.now());
    }

    @Test
    @DisplayName("Get me returns user profile")
    void testGetMe() {
        UserResponse responseDto = new UserResponse(1L, "John Doe", "john@example.com", "+1234567890", Role.USER, true, null, LocalDateTime.now());
        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser));
        when(authService.mapToUserResponse(sampleUser)).thenReturn(responseDto);

        UserResponse result = userService.getMe(1L);
        assertNotNull(result);
        assertEquals("john@example.com", result.getEmail());
    }

    @Test
    @DisplayName("Update me modifies full name and phone")
    void testUpdateMe() {
        UpdateUserRequest request = new UpdateUserRequest("Johnathan Doe", "+999888777");
        UserResponse updatedDto = new UserResponse(1L, "Johnathan Doe", "john@example.com", "+999888777", Role.USER, true, null, LocalDateTime.now());

        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser));
        when(userRepository.save(any(User.class))).thenReturn(sampleUser);
        when(authService.mapToUserResponse(sampleUser)).thenReturn(updatedDto);

        UserResponse result = userService.updateMe(1L, request);
        assertNotNull(result);
        assertEquals("Johnathan Doe", result.getFullName());
    }

    @Test
    @DisplayName("Change password with valid current password updates password")
    void testChangePasswordSuccess() {
        ChangePasswordRequest request = new ChangePasswordRequest("OldPassword123", "NewPassword456");

        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("OldPassword123", "encoded_old_pwd")).thenReturn(true);
        when(passwordEncoder.encode("NewPassword456")).thenReturn("encoded_new_pwd");

        assertDoesNotThrow(() -> userService.changePassword(1L, request));
        verify(userRepository).save(sampleUser);
    }

    @Test
    @DisplayName("Change password with wrong current password throws BadRequestException")
    void testChangePasswordWrongCurrent() {
        ChangePasswordRequest request = new ChangePasswordRequest("WrongPassword", "NewPassword456");

        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("WrongPassword", "encoded_old_pwd")).thenReturn(false);

        assertThrows(BadRequestException.class, () -> userService.changePassword(1L, request));
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Create property manager sets PROPERTY_MANAGER role and propertyId")
    void testCreatePropertyManager() {
        CreateManagerRequest request = new CreateManagerRequest("Manager A", "mgr@starlight.com", "+11223344", "Manager@123", 10L);
        UserResponse managerDto = new UserResponse(2L, "Manager A", "mgr@starlight.com", "+11223344", Role.PROPERTY_MANAGER, true, 10L, LocalDateTime.now());

        when(userRepository.existsByEmail("mgr@starlight.com")).thenReturn(false);
        when(passwordEncoder.encode("Manager@123")).thenReturn("encoded_mgr_pwd");
        when(userRepository.save(any(User.class))).thenAnswer(i -> {
            User u = i.getArgument(0);
            u.setId(2L);
            return u;
        });
        when(authService.mapToUserResponse(any(User.class))).thenReturn(managerDto);

        UserResponse result = userService.createPropertyManager(request);
        assertNotNull(result);
        assertEquals(Role.PROPERTY_MANAGER, result.getRole());
        assertEquals(10L, result.getPropertyId());
    }
}
