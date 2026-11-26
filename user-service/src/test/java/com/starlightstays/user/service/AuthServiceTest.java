package com.starlightstays.user.service;

import com.starlightstays.user.dto.*;
import com.starlightstays.user.entity.OtpToken;
import com.starlightstays.user.entity.Role;
import com.starlightstays.user.entity.User;
import com.starlightstays.user.exception.AccountLockedException;
import com.starlightstays.user.exception.BadRequestException;
import com.starlightstays.user.exception.DuplicateResourceException;
import com.starlightstays.user.repository.OtpTokenRepository;
import com.starlightstays.user.repository.PasswordResetTokenRepository;
import com.starlightstays.user.repository.UserRepository;
import com.starlightstays.user.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private OtpTokenRepository otpTokenRepository;

    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Mock
    private CaptchaService captchaService;

    @Mock
    private NotificationService notificationService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @InjectMocks
    private AuthService authService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = new User();
        sampleUser.setId(1L);
        sampleUser.setFullName("John Doe");
        sampleUser.setEmail("john@example.com");
        sampleUser.setPhone("+1234567890");
        sampleUser.setPasswordHash("encoded_pwd");
        sampleUser.setRole(Role.USER);
        sampleUser.setEnabled(true);
        sampleUser.setFailedAttempts(0);
        sampleUser.setCreatedAt(LocalDateTime.now());
    }

    @Test
    @DisplayName("Register with valid captcha and unique email succeeds")
    void testRegisterSuccess() {
        RegisterRequest request = new RegisterRequest();
        request.setFullName("John Doe");
        request.setEmail("john@example.com");
        request.setPhone("+1234567890");
        request.setPassword("Password@123");
        request.setCaptchaId("cid-123");
        request.setCaptchaAnswer("12");

        when(captchaService.validateCaptcha("cid-123", "12")).thenReturn(true);
        when(userRepository.existsByEmail("john@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password@123")).thenReturn("encoded_pwd");
        when(userRepository.save(any(User.class))).thenReturn(sampleUser);

        UserResponse response = authService.register(request);
        assertNotNull(response);
        assertEquals("john@example.com", response.getEmail());
        assertEquals(Role.USER, response.getRole());
    }

    @Test
    @DisplayName("Register with invalid captcha throws BadRequestException")
    void testRegisterInvalidCaptcha() {
        RegisterRequest request = new RegisterRequest();
        request.setCaptchaId("cid-invalid");
        request.setCaptchaAnswer("wrong");

        when(captchaService.validateCaptcha("cid-invalid", "wrong")).thenReturn(false);

        assertThrows(BadRequestException.class, () -> authService.register(request));
    }

    @Test
    @DisplayName("Register with duplicate email throws DuplicateResourceException")
    void testRegisterDuplicateEmail() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("existing@example.com");
        request.setCaptchaId("cid-123");
        request.setCaptchaAnswer("12");

        when(captchaService.validateCaptcha("cid-123", "12")).thenReturn(true);
        when(userRepository.existsByEmail("existing@example.com")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> authService.register(request));
    }

    @Test
    @DisplayName("Login step 1 with correct credentials sends OTP and returns tempToken")
    void testLoginSuccess() {
        LoginRequest request = new LoginRequest();
        request.setEmail("john@example.com");
        request.setPassword("Password@123");
        request.setCaptchaId("cid-123");
        request.setCaptchaAnswer("12");

        when(captchaService.validateCaptcha("cid-123", "12")).thenReturn(true);
        when(userRepository.findByEmail("john@example.com")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("Password@123", "encoded_pwd")).thenReturn(true);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed_otp");

        LoginResponse response = authService.login(request);
        assertNotNull(response);
        assertNotNull(response.getTempToken());
        assertTrue(response.getMessage().contains("OTP"));
        verify(notificationService).sendOtp(eq("john@example.com"), anyString());
        verify(otpTokenRepository).save(any(OtpToken.class));
    }

    @Test
    @DisplayName("Login with invalid password increments failed attempts")
    void testLoginBadPasswordIncrementsAttempts() {
        LoginRequest request = new LoginRequest();
        request.setEmail("john@example.com");
        request.setPassword("WrongPassword");
        request.setCaptchaId("cid-123");
        request.setCaptchaAnswer("12");

        when(captchaService.validateCaptcha("cid-123", "12")).thenReturn(true);
        when(userRepository.findByEmail("john@example.com")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("WrongPassword", "encoded_pwd")).thenReturn(false);

        assertThrows(BadCredentialsException.class, () -> authService.login(request));
        assertEquals(1, sampleUser.getFailedAttempts());
        verify(userRepository).save(sampleUser);
    }

    @Test
    @DisplayName("Login lockout triggers after 5 failed attempts")
    void testLoginLockoutAfter5FailedAttempts() {
        sampleUser.setFailedAttempts(4); // 5th failed attempt next

        LoginRequest request = new LoginRequest();
        request.setEmail("john@example.com");
        request.setPassword("WrongPassword");
        request.setCaptchaId("cid-123");
        request.setCaptchaAnswer("12");

        when(captchaService.validateCaptcha("cid-123", "12")).thenReturn(true);
        when(userRepository.findByEmail("john@example.com")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("WrongPassword", "encoded_pwd")).thenReturn(false);

        assertThrows(AccountLockedException.class, () -> authService.login(request));
        assertEquals(5, sampleUser.getFailedAttempts());
        assertNotNull(sampleUser.getLockedUntil());
        assertTrue(sampleUser.getLockedUntil().isAfter(LocalDateTime.now()));
    }

    @Test
    @DisplayName("Verify OTP with valid tempToken and OTP code returns access & refresh tokens")
    void testVerifyOtpSuccess() {
        VerifyOtpRequest request = new VerifyOtpRequest("temp-token-xyz", "123456");

        OtpToken otpToken = new OtpToken("john@example.com", "hashed_otp", "temp-token-xyz", LocalDateTime.now().plusMinutes(5));
        when(otpTokenRepository.findByTempTokenAndUsedFalse("temp-token-xyz")).thenReturn(Optional.of(otpToken));
        when(passwordEncoder.matches("123456", "hashed_otp")).thenReturn(true);
        when(userRepository.findByEmail("john@example.com")).thenReturn(Optional.of(sampleUser));
        when(jwtTokenProvider.generateAccessToken(sampleUser)).thenReturn("access-jwt");
        when(jwtTokenProvider.generateRefreshToken(sampleUser)).thenReturn("refresh-jwt");

        AuthResponse response = authService.verifyOtp(request);
        assertNotNull(response);
        assertEquals("access-jwt", response.getAccessToken());
        assertEquals("refresh-jwt", response.getRefreshToken());
        assertTrue(otpToken.isUsed());
    }

    @Test
    @DisplayName("Verify OTP with invalid code throws BadRequestException")
    void testVerifyOtpInvalidCode() {
        VerifyOtpRequest request = new VerifyOtpRequest("temp-token-xyz", "999999");

        OtpToken otpToken = new OtpToken("john@example.com", "hashed_otp", "temp-token-xyz", LocalDateTime.now().plusMinutes(5));
        when(otpTokenRepository.findByTempTokenAndUsedFalse("temp-token-xyz")).thenReturn(Optional.of(otpToken));
        when(passwordEncoder.matches("999999", "hashed_otp")).thenReturn(false);

        assertThrows(BadRequestException.class, () -> authService.verifyOtp(request));
        assertFalse(otpToken.isUsed());
    }

    @Test
    @DisplayName("Forgot password returns generic message without leaking email existence")
    void testForgotPasswordGenericResponse() {
        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setEmail("unknown@example.com");
        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        String message = authService.forgotPassword(request);
        assertNotNull(message);
        assertTrue(message.contains("If your email is registered"));
    }
}
