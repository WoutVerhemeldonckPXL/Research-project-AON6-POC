package be.pxl.handshake.controller;

import be.pxl.handshake.model.AppUser;
import be.pxl.handshake.repository.AppUserRepository;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/device")
@RequiredArgsConstructor
@Slf4j
public class DeviceController {

    private final AppUserRepository userRepository;

    @PostMapping("/set-primary")
    public ResponseEntity<?> setPrimaryDevice(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String credentialId = (String) session.getAttribute("credentialId");

        if (userId == null || credentialId == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Niet ingelogd via WebAuthn"));
        }

        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Gebruiker niet gevonden"));

        if (user.hasPrimaryDevice()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Primair device is al geregistreerd en kan niet gewijzigd worden"
            ));
        }

        user.setPrimaryCredentialId(credentialId);
        userRepository.save(user);

        log.info("Primair device geregistreerd voor {} (credential: {})",
                user.getEmail(), credentialId.substring(0, 16) + "...");

        return ResponseEntity.ok(Map.of(
                "message", "Dit apparaat is nu je beurs-apparaat",
                "primaryCredentialId", credentialId
        ));
    }

    @GetMapping("/status")
    public ResponseEntity<?> getDeviceStatus(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String credentialId = (String) session.getAttribute("credentialId");

        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Niet ingelogd"));
        }

        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Gebruiker niet gevonden"));

        boolean isPrimary = credentialId != null && credentialId.equals(user.getPrimaryCredentialId());

        return ResponseEntity.ok(Map.of(
                "hasPrimaryDevice", user.hasPrimaryDevice(),
                "isPrimaryDevice", isPrimary,
                "currentCredentialId", credentialId != null ? credentialId : ""
        ));
    }
}
