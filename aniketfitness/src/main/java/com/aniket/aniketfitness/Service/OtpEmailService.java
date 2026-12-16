package com.aniket.aniketfitness.Service;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class OtpEmailService {
    private final RestClient restClient;
    private final String apiKey;
    private final String senderEmail;
    private final String senderName;

    public OtpEmailService(
        @Value("${app.brevo.api-key:}") String apiKey,
        @Value("${app.otp.sender-email:}") String senderEmail,
        @Value("${app.otp.sender-name:AniketFitness}") String senderName
    ) {
        this.apiKey = apiKey;
        this.senderEmail = senderEmail;
        this.senderName = senderName;
        this.restClient = RestClient.builder().baseUrl("https://api.brevo.com/v3").build();
    }

    public void sendOtp(String email, String code, String purpose) {
        if (apiKey.isBlank() || senderEmail.isBlank()) {
            throw new IllegalStateException("OTP email settings are missing. Configure the Brevo API key and sender email.");
        }
        boolean isLogin = "LOGIN".equals(purpose);
        String action = isLogin ? "sign in to your account" : "complete your registration";
        String subject = isLogin
            ? "Aniket Fitness — Your Login OTP: " + code
            : "Welcome to Aniket Fitness — Verify Your Email: " + code;
        String html = "<div style=\"font-family:'Segoe UI',Arial,sans-serif;max-width:520px;margin:auto;padding:24px;border:1px solid #e5e7eb;border-radius:16px;background:#ffffff;color:#111315\">"
            + "<p style=\"margin:0 0 6px;font-size:12px;font-weight:700;letter-spacing:1.2px;text-transform:uppercase;color:#b68d35\">Aniket Fitness</p>"
            + "<h2 style=\"margin:0 0 12px;font-size:20px;color:#111315\">Verification Code</h2>"
            + "<p style=\"margin:0 0 16px;font-size:14px;color:#4b5563\">Use the 6-digit code below to " + action + ":</p>"
            + "<div style=\"padding:14px 18px;border-radius:12px;background:#111315;color:#d2b878;font-size:30px;font-weight:700;letter-spacing:8px;text-align:center\">" + code + "</div>"
            + "<p style=\"margin:16px 0 0;font-size:12px;color:#6b7280\">This code expires in 5 minutes. If you did not request it, you can safely ignore this email.</p></div>";
        Map<String, Object> body = Map.of(
            "sender", Map.of("name", senderName, "email", senderEmail),
            "to", List.of(Map.of("email", email)),
            "subject", subject,
            "htmlContent", html
        );
        restClient.post()
            .uri("/smtp/email")
            .header("api-key", apiKey)
            .contentType(MediaType.APPLICATION_JSON)
            .body(body)
            .retrieve()
            .toBodilessEntity();
    }
}
