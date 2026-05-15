# PXL Handshake - Proof of Concept

## Wat is dit?
Een PoC die aantoont dat studenten alleen op hun **primaire device** QR-codes kunnen genereren voor handshake-registratie, zelfs als ze op meerdere apparaten ingelogd zijn.

## Beveiligingsmechanismen
1. **WebAuthn (Passkeys)** - Login via biometrie/PIN, device-gebonden
2. **Primair Device** - Eén apparaat wordt aangewezen als beurs-apparaat (permanent)
3. **Tijdgebonden QR** - QR-code is 30 seconden geldig (HMAC-gesigneerd)

## Vereisten
- Java 21+
- Een browser die WebAuthn ondersteunt (Chrome, Safari, Firefox, Edge)
- **HTTPS** of **localhost** (WebAuthn vereist een secure context)

## Opstarten
```bash
./gradlew bootRun
```
Open http://localhost:8080

## Demo Flow
1. **Account aanmaken** - e-mail + wachtwoord
2. **Passkey registreren** - koppelt dit apparaat aan je account (biometrie/PIN)
3. **Inloggen** - via passkey (WebAuthn)
4. **Primair device instellen** - eerste keer "Genereer QR" → bevestig
5. **QR genereren** - alleen op primair device
6. **Simuleer scan** - test de HMAC-validatie en tijdscontrole

## Testen (fraude-scenario's)
- Registreer passkey op een **tweede apparaat** (andere browser/incognito)
- Log in op het tweede apparaat → je kunt het dashboard zien
- Probeer QR te genereren → **GEBLOKKEERD** (niet primair device)

## Shortcuts (PoC)
| Onderdeel | PoC | Productie |
|-----------|-----|-----------|
| WebAuthn server-side verificatie | Credential ID check alleen | Volledige signature verificatie met WebAuthn4J |
| Challenge opslag | ConcurrentHashMap (in-memory) | Redis of database |
| Sign count validatie | Niet geïmplementeerd | Valideer en blokkeer bij replay |
| Bedrijfsaccounts | Gesimuleerd met knop | Aparte bedrijfslogin + QR scanner |
| Database | H2 in-memory | PostgreSQL |
| HTTPS | Localhost uitzondering | Verplicht TLS certificaat |

## Techstack
- Backend: Spring Boot 3.4 + Spring Security + JPA + H2
- Frontend: Vanilla HTML/JS (geen framework voor simpliciteit)
- WebAuthn: Browser `navigator.credentials` API
- QR: HMAC-SHA256 gesigneerde payloads

## Projectstructuur
```
src/main/java/be/pxl/handshake/
├── config/          SecurityConfig
├── controller/      AuthController, DeviceController, QrController, HandshakeController
├── model/           AppUser, WebAuthnCredential, Handshake
├── repository/      JPA repositories
└── service/         WebAuthnService, QrService, HandshakeService

src/main/resources/
├── static/          index.html (frontend)
└── application.yml  configuratie
```
