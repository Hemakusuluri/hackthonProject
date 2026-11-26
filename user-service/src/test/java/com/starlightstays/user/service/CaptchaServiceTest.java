package com.starlightstays.user.service;

import com.starlightstays.user.dto.CaptchaResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CaptchaServiceTest {

    private CaptchaService captchaService;

    @BeforeEach
    void setUp() {
        captchaService = new CaptchaService();
    }

    @Test
    @DisplayName("Generate captcha returns valid question and answer can be validated")
    void testGenerateAndValidateCaptcha() {
        CaptchaResponse response = captchaService.generateCaptcha();
        assertNotNull(response.getCaptchaId());
        assertNotNull(response.getQuestion());
        assertTrue(response.getQuestion().startsWith("What is "));

        // Extract numbers from "What is A + B?"
        String q = response.getQuestion().replace("What is ", "").replace("?", "").trim();
        String[] parts = q.split("\\+");
        int expectedSum = Integer.parseInt(parts[0].trim()) + Integer.parseInt(parts[1].trim());

        // Validate correct answer
        boolean valid = captchaService.validateCaptcha(response.getCaptchaId(), String.valueOf(expectedSum));
        assertTrue(valid);

        // Validate single-use: second attempt should fail
        boolean secondAttempt = captchaService.validateCaptcha(response.getCaptchaId(), String.valueOf(expectedSum));
        assertFalse(secondAttempt);
    }

    @Test
    @DisplayName("Invalid answer returns false")
    void testInvalidAnswer() {
        CaptchaResponse response = captchaService.generateCaptcha();
        boolean valid = captchaService.validateCaptcha(response.getCaptchaId(), "99999");
        assertFalse(valid);
    }

    @Test
    @DisplayName("Non-existent captcha id returns false")
    void testNonExistentCaptcha() {
        boolean valid = captchaService.validateCaptcha("unknown-id", "10");
        assertFalse(valid);
    }
}
