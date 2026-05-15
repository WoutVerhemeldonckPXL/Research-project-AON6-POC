package be.pxl.handshake.controller;

import be.pxl.handshake.model.AppUser;
import be.pxl.handshake.model.WebAuthnCredential;
import be.pxl.handshake.repository.AppUserRepository;
import be.pxl.handshake.service.WebAuthnService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final WebAuthnService webAuthnService;

    @PostMapping("/api/auth/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        String password = body.get("password");
        String displayName = body.get("displayName");

        if (email == null || password == null || displayName == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Alle velden zijn verplicht"));
        }

        if (userRepository.existsByEmail(email)) {
            return ResponseEntity.badRequest().body(Map.of("error", "E-mailadres is al geregistreerd"));
        }

        AppUser user = new AppUser();
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setDisplayName(displayName);
        userRepository.save(user);

        log.info("Account aangemaakt: {}", email);
        return ResponseEntity.ok(Map.of("message", "Account aangemaakt", "userId", user.getId()));
    }

    @PostMapping("/webauthn/register/options")
    public ResponseEntity<?> getRegistrationOptions(@RequestBody Map<String, String> body, HttpSession session) {
        String email = body.get("email");
        String password = body.get("password");

        AppUser user = userRepository.findByEmail(email).orElse(null);
        if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
            return ResponseEntity.status(401).body(Map.of("error", "Ongeldige inloggegevens"));
        }

        Map<String, Object> options = webAuthnService.generateRegistrationOptions(user);
        session.setAttribute("registering_user_id", user.getId());

        return ResponseEntity.ok(options);
    }

    @PostMapping("/webauthn/register")
    public ResponseEntity<?> completeRegistration(@RequestBody Map<String, String> body, HttpSession session) {
        Long userId = (Long) session.getAttribute("registering_user_id");
        if (userId == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Geen registratie-sessie gevonden"));
        }

        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Gebruiker niet gevonden"));

        String credentialId = body.get("credentialId");
        byte[] attestationObject = Base64.getUrlDecoder().decode(body.get("attestationObject"));
        byte[] clientDataJSON = Base64.getUrlDecoder().decode(body.get("clientDataJSON"));

        WebAuthnCredential credential = webAuthnService.saveRegistration(
                user, credentialId, attestationObject, clientDataJSON);

        session.removeAttribute("registering_user_id");

        return ResponseEntity.ok(Map.of(
                "message", "Passkey geregistreerd",
                "credentialId", credential.getCredentialId()
        ));
    }

    @PostMapping("/webauthn/login/options")
    public ResponseEntity<?> getAuthenticationOptions() {
        Map<String, Object> options = webAuthnService.generateAuthenticationOptions();
        return ResponseEntity.ok(options);
    }

    @PostMapping("/webauthn/login")
    public ResponseEntity<?> completeAuthentication(@RequestBody Map<String, String> body, HttpSession session) {
        String credentialId = body.get("credentialId");

        WebAuthnService.AuthenticationResult result = webAuthnService.verifyAuthentication(credentialId);
        AppUser user = result.user();

        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                user, null, Collections.emptyList());
        SecurityContextHolder.getContext().setAuthentication(auth);
        session.setAttribute("SPRING_SECURITY_CONTEXT", SecurityContextHolder.getContext());
        session.setAttribute("userId", user.getId());
        session.setAttribute("credentialId", result.credentialId());

        return ResponseEntity.ok(Map.of(
                "message", "Ingelogd",
                "userId", user.getId(),
                "email", user.getEmail(),
                "displayName", user.getDisplayName(),
                "credentialId", result.credentialId(),
                "hasPrimaryDevice", user.hasPrimaryDevice(),
                "isPrimaryDevice", result.credentialId().equals(
                        user.getPrimaryCredentialId() != null ? user.getPrimaryCredentialId() : "")
        ));
    }

    @GetMapping("/api/auth/me")
    public ResponseEntity<?> getCurrentUser(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Niet ingelogd"));
        }

        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Gebruiker niet gevonden"));

        String credentialId = (String) session.getAttribute("credentialId");

        return ResponseEntity.ok(Map.of(
                "userId", user.getId(),
                "email", user.getEmail(),
                "displayName", user.getDisplayName(),
                "hasPrimaryDevice", user.hasPrimaryDevice(),
                "isPrimaryDevice", credentialId != null &&
                        credentialId.equals(user.getPrimaryCredentialId()),
                "credentialId", credentialId != null ? credentialId : ""
        ));
    }

    @PostMapping("/api/auth/logout")
    public ResponseEntity<?> logout(HttpSession session) {
        session.invalidate();
        SecurityContextHolder.clearContext();
        return ResponseEntity.ok(Map.of("message", "Uitgelogd"));
    }
}
