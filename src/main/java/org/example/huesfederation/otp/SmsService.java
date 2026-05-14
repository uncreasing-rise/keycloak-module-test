package org.example.huesfederation.otp;

public interface SmsService {
    void sendOtp(String phone, String otp);
}
