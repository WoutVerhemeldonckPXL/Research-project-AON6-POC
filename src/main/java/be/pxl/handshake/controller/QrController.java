package be.pxl.handshake.controller;

import be.pxl.handshake.model.AppUser;
import be.pxl.handshake.repository.AppUserRepository;
import be.pxl.handshake.service.QrService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/qr")
@RequiredArgsConstructor
public class QrController {

    private final QrService qrService;
    private final AppUserRepository userRepository;

    @GetMapping("/generate")
    public ResponseEntity<?> generateQr(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String credentialId = (String) session.getAttribute("credentialId");

        if (userId == null || credentialId == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Niet ingelogd via WebAuthn"));
        }

        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Gebruiker niet gevonden"));

        if (!user.hasPrimaryDevice()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "NO_PRIMARY_DEVICE",
                    "message", "Je hebt nog geen beurs-apparaat geregistreerd"
            ));
        }

        if (!credentialId.equals(user.getPrimaryCredentialId())) {
            return ResponseEntity.status(403).body(Map.of(
                    "error", "NOT_PRIMARY_DEVICE",
                    "message", "QR-codes kunnen alleen gegenereerd worden op je beurs-apparaat"
            ));
        }

        Map<String, Object> qrPayload = qrService.generateQrPayload(user);
        return ResponseEntity.ok(qrPayload);
    }
}
