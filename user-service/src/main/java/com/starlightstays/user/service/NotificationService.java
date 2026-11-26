package com.starlightstays.user.service;

public interface NotificationService {
    void sendOtp(String toEmail, String otp);
    void sendPasswordReset(String toEmail, String resetToken);
}
