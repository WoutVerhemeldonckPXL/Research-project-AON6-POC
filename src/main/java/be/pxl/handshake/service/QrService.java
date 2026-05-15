package be.pxl.handshake.service;

import be.pxl.handshake.model.AppUser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.LinkedHashMap;

@Service
@Slf4j
public class QrService {

    @Value("${app.qr.hmac-secret}")
    private String hmacSecret;

    @Value("${app.qr.validity-seconds}")
    private int validitySeconds;

    public Map<String, Object> generateQrPayload(AppUser user) {
        long timestamp = Instant.now().getEpochSecond();
        String data = user.getId() + ":" + timestamp;
        String hmac = computeHmac(data);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("studentId", user.getId());
        payload.put("timestamp", timestamp);
        payload.put("hmac", hmac);
        payload.put("expiresAt", timestamp + validitySeconds);

        return payload;
    }

    public QrValidationResult validateQrPayload(Long studentId, long timestamp, String hmac) {
        // Check expiry
        long now = Instant.now().getEpochSecond();
        if (now - timestamp > validitySeconds) {
            return new QrValidationResult(false, "QR code is verlopen", null);
        }

        // Verify HMAC
        String data = studentId + ":" + timestamp;
        String expectedHmac = computeHmac(data);
        if (!expectedHmac.equals(hmac)) {
            return new QrValidationResult(false, "Ongeldige QR code (HMAC mismatch)", null);
        }

        return new QrValidationResult(true, "Geldig", studentId);
    }

    private String computeHmac(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(
                    hmacSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKey);
            byte[] hmacBytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hmacBytes);
        } catch (Exception e) {
            throw new RuntimeException("HMAC computation failed", e);
        }
    }

    public record QrValidationResult(boolean valid, String message, Long studentId) {}
}
