package be.pxl.handshake.service;

import be.pxl.handshake.model.AppUser;
import be.pxl.handshake.model.WebAuthnCredential;
import be.pxl.handshake.repository.AppUserRepository;
import be.pxl.handshake.repository.WebAuthnCredentialRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class WebAuthnService {

    private final WebAuthnCredentialRepository credentialRepository;
    private final AppUserRepository userRepository;

    @Value("${app.webauthn.rp-id}")
    private String rpId;

    @Value("${app.webauthn.rp-name}")
    private String rpName;

    private final ConcurrentHashMap<String, String> challengeStore = new ConcurrentHashMap<>();

    public Map<String, Object> generateRegistrationOptions(AppUser user) {
        String challenge = generateChallenge();
        challengeStore.put("reg_" + user.getId(), challenge);

        Map<String, Object> options = new LinkedHashMap<>();
        options.put("challenge", challenge);

        options.put("rp", Map.of("id", rpId, "name", rpName));

        options.put("user", Map.of(
                "id", Base64.getUrlEncoder().withoutPadding()
                        .encodeToString(user.getId().toString().getBytes()),
                "name", user.getEmail(),
                "displayName", user.getDisplayName()
        ));

        options.put("pubKeyCredParams", List.of(
                Map.of("type", "public-key", "alg", -7),   // ES256
                Map.of("type", "public-key", "alg", -257)  // RS256
        ));

        options.put("authenticatorSelection", Map.of(
                "authenticatorAttachment", "platform",
                "userVerification", "required",
                "residentKey", "required",
                "requireResidentKey", true
        ));

        options.put("timeout", 60000);
        options.put("attestation", "none");

        // Bestaande credentials uitsluiten
        List<Map<String, String>> exclude = credentialRepository.findByUserId(user.getId()).stream()
                .map(c -> Map.of("type", "public-key", "id", c.getCredentialId()))
                .toList();
        if (!exclude.isEmpty()) {
            options.put("excludeCredentials", exclude);
        }

        return options;
    }

    public WebAuthnCredential saveRegistration(AppUser user, String credentialId,
                                                byte[] attestationObject, byte[] clientDataJSON) {
        String storedChallenge = challengeStore.remove("reg_" + user.getId());
        if (storedChallenge == null) {
            throw new IllegalStateException("Geen registratie-challenge gevonden");
        }

        WebAuthnCredential credential = new WebAuthnCredential();
        credential.setCredentialId(credentialId);
        credential.setAttestationObject(attestationObject);
        credential.setClientDataJSON(clientDataJSON);
        credential.setPublicKey(new byte[0]);
        credential.setSignCount(0);
        credential.setUser(user);

        log.info("Passkey opgeslagen voor {} (credential: {}...)",
                user.getEmail(), credentialId.substring(0, Math.min(16, credentialId.length())));

        return credentialRepository.save(credential);
    }

    public Map<String, Object> generateAuthenticationOptions() {
        String challenge = generateChallenge();

        challengeStore.put("auth_" + challenge, challenge);

        Map<String, Object> options = new LinkedHashMap<>();
        options.put("challenge", challenge);
        options.put("rpId", rpId);
        options.put("timeout", 60000);
        options.put("userVerification", "required");

        return options;
    }

    public AuthenticationResult verifyAuthentication(String credentialId) {
        WebAuthnCredential credential = credentialRepository.findByCredentialId(credentialId)
                .orElseThrow(() -> new IllegalArgumentException("Onbekend credential ID"));

        AppUser user = credential.getUser();

        credential.setSignCount(credential.getSignCount() + 1);
        credentialRepository.save(credential);

        log.info("Login via WebAuthn: {} (credential: {}...)",
                user.getEmail(), credentialId.substring(0, Math.min(16, credentialId.length())));

        return new AuthenticationResult(user, credentialId);
    }

    private String generateChallenge() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public record AuthenticationResult(AppUser user, String credentialId) {}
}
