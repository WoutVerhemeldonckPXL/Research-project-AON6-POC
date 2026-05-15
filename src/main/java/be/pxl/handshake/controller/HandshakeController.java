package be.pxl.handshake.controller;

import be.pxl.handshake.model.Handshake;
import be.pxl.handshake.service.HandshakeService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/handshake")
@RequiredArgsConstructor
public class HandshakeController {

    private final HandshakeService handshakeService;

    @PostMapping("/register")
    public ResponseEntity<?> registerHandshake(@RequestBody Map<String, Object> body) {
        try {
            Long studentId = Long.valueOf(body.get("studentId").toString());
            long timestamp = Long.parseLong(body.get("timestamp").toString());
            String hmac = body.get("hmac").toString();

            Handshake handshake = handshakeService.registerHandshake(studentId, timestamp, hmac);

            return ResponseEntity.ok(Map.of(
                    "message", "Handshake geregistreerd",
                    "handshakeId", handshake.getId(),
                    "scannedAt", handshake.getScannedAt().toString()
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/overview")
    public ResponseEntity<?> getOverview(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Niet ingelogd"));
        }

        List<Handshake> handshakes = handshakeService.getHandshakesForStudent(userId);
        long count = handshakeService.getHandshakeCount(userId);

        List<Map<String, Object>> list = handshakes.stream()
                .map(h -> Map.<String, Object>of(
                        "id", h.getId(),
                        "scannedAt", h.getScannedAt().toString()
                ))
                .toList();

        return ResponseEntity.ok(Map.of(
                "handshakes", list,
                "count", count
        ));
    }
}
