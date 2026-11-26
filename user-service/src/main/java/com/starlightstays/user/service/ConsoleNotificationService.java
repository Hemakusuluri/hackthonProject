package com.starlightstays.user.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "notification.provider", havingValue = "console", matchIfMissing = true)
public class ConsoleNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(ConsoleNotificationService.class);

    @Override
    public void sendOtp(String toEmail, String otp) {
        log.info("=================================================");
        log.info("[NOTIFICATION] To: {}", toEmail);
        log.info("[NOTIFICATION] Subject: Your Starlight Stays Login OTP");
        log.info("[NOTIFICATION] OTP: {} (Valid for 5 minutes)", otp);
        log.info("=================================================");
    }

    @Override
    public void sendPasswordReset(String toEmail, String resetToken) {
        log.info("=================================================");
        log.info("[NOTIFICATION] To: {}", toEmail);
        log.info("[NOTIFICATION] Subject: Starlight Stays Password Reset");
        log.info("[NOTIFICATION] Reset Token: {} (Valid for 30 minutes)", resetToken);
        log.info("=================================================");
    }
}
