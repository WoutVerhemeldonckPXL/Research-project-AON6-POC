package be.pxl.handshake.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "webauthn_credential")
@Getter
@Setter
@NoArgsConstructor
public class WebAuthnCredential {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "credential_id", unique = true, nullable = false, length = 1024)
    private String credentialId;

    @Lob
    @Column(name = "public_key", nullable = false)
    private byte[] publicKey;

    @Column(name = "sign_count")
    private long signCount;

    @Column(name = "attestation_object")
    @Lob
    private byte[] attestationObject;

    @Column(name = "client_data_json")
    @Lob
    private byte[] clientDataJSON;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;
}
