package com.starlightstays.user.service;

import com.starlightstays.user.dto.CaptchaResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CaptchaService {

    private static final Logger log = LoggerFactory.getLogger(CaptchaService.class);
    private static final long EXPIRY_SECONDS = 180; // 3 minutes

    private static class CaptchaRecord {
        final String answer;
        final Instant expiresAt;

        CaptchaRecord(String answer, Instant expiresAt) {
            this.answer = answer;
            this.expiresAt = expiresAt;
        }
    }

    private final Map<String, CaptchaRecord> store = new ConcurrentHashMap<>();
    private final Random random = new Random();

    public CaptchaResponse generateCaptcha() {
        // Clean up expired entries periodically
        cleanupExpired();

        int a = random.nextInt(10) + 1;
        int b = random.nextInt(10) + 1;
        int sum = a + b;

        String captchaId = UUID.randomUUID().toString();
        String question = String.format("What is %d + %d?", a, b);

        store.put(captchaId, new CaptchaRecord(String.valueOf(sum), Instant.now().plusSeconds(EXPIRY_SECONDS)));
        log.debug("Generated captcha: id={}, question='{}', answer={}", captchaId, question, sum);

        return new CaptchaResponse(captchaId, question);
    }

    public boolean validateCaptcha(String captchaId, String answer) {
        if (captchaId == null || answer == null) {
            return false;
        }

        CaptchaRecord record = store.remove(captchaId); // Single use
        if (record == null) {
            log.warn("Captcha id not found or already used: {}", captchaId);
            return false;
        }

        if (Instant.now().isAfter(record.expiresAt)) {
            log.warn("Captcha expired for id: {}", captchaId);
            return false;
        }

        boolean valid = record.answer.trim().equalsIgnoreCase(answer.trim());
        log.debug("Captcha validation for id {}: {}", captchaId, valid);
        return valid;
    }

    private void cleanupExpired() {
        Instant now = Instant.now();
        store.entrySet().removeIf(entry -> now.isAfter(entry.getValue().expiresAt));
    }
}
