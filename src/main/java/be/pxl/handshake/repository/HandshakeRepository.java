package be.pxl.handshake.repository;

import be.pxl.handshake.model.Handshake;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HandshakeRepository extends JpaRepository<Handshake, Long> {
    List<Handshake> findByStudentIdOrderByScannedAtDesc(Long studentId);
    long countByStudentId(Long studentId);
}
