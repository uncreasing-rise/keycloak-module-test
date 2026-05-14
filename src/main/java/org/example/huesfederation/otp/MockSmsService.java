package org.example.huesfederation.otp;

import org.jboss.logging.Logger;

public class MockSmsService implements SmsService {

    private static final Logger logger = Logger.getLogger(MockSmsService.class);

    private static final int VISIBLE_DIGITS = 4;

    @Override
    public void sendOtp(String phone, String otp) {
        logger.infof("[MOCK] OTP %s sent to %s", otp, maskPhone(phone));
    }

    String maskPhone(String phone) {
        String digits = phone.replaceAll("\\D", "");

        if (digits.length() < VISIBLE_DIGITS) {
            return "****";
        }

        String stars = "*".repeat(digits.length() - VISIBLE_DIGITS);
        return stars + digits.substring(digits.length() - VISIBLE_DIGITS);
    }
}