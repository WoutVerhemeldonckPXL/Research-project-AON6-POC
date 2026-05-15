package be.pxl.handshake.service;

import be.pxl.handshake.model.AppUser;
import be.pxl.handshake.model.Handshake;
import be.pxl.handshake.repository.AppUserRepository;
import be.pxl.handshake.repository.HandshakeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class HandshakeService {

    private final HandshakeRepository handshakeRepository;
    private final AppUserRepository userRepository;
    private final QrService qrService;

    public Handshake registerHandshake(Long studentId, long timestamp, String hmac) {
        QrService.QrValidationResult result = qrService.validateQrPayload(studentId, timestamp, hmac);

        if (!result.valid()) {
            throw new IllegalArgumentException(result.message());
        }

        AppUser student = userRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student niet gevonden"));

        Handshake handshake = new Handshake();
        handshake.setStudent(student);
        handshake.setScannedAt(LocalDateTime.now());
        handshake.setCredentialIdUsed(student.getPrimaryCredentialId());

        return handshakeRepository.save(handshake);
    }

    public List<Handshake> getHandshakesForStudent(Long studentId) {
        return handshakeRepository.findByStudentIdOrderByScannedAtDesc(studentId);
    }

    public long getHandshakeCount(Long studentId) {
        return handshakeRepository.countByStudentId(studentId);
    }
}
