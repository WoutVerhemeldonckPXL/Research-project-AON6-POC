# QR Code Tampering Detection Demo

## Overview

The QR code generation interface now includes a **Tampering Detection Test** section that allows you to:

1. Generate a valid QR code
2. Modify the student ID or HMAC signature
3. Scan the tampered QR code
4. See the HMAC validation fail with a clear error message

This demonstrates that the HMAC signature prevents forged or tampered QR codes from being accepted.

## How It Works

### Step 1: Generate QR Code

- Click "Genereer QR Code" button
- The original QR payload is displayed with:
  - Student ID
  - Timestamp
  - HMAC signature
  - Expiration time

### Step 2: Tamper with the QR Code

The "🧪 Test Tampering Detection" section provides:

- **Student ID field**: Contains the original student ID
- **HMAC Signature field**: Contains the original HMAC
- **"Wijzig Payload" button**: Applies your changes and logs what was modified
- **"Scan Getamperde QR Code" button**: Scans the modified QR code

### Step 3: Test Scenarios

#### Scenario A: Valid Scan (No Tampering)

1. Click "Simuleer Scan door Bedrijf" (green button)
2. Result: ✓ Handshake registered successfully
3. Log shows: "Handshake geregistreerd!"

#### Scenario B: Tampered Student ID

1. Change the Student ID field (e.g., from `123` to `999`)
2. Click "Wijzig Payload" (yellow button)
3. Log shows what changed: "Student ID: 123 → 999"
4. Click "Scan Getamperde QR Code" (red button)
5. Result: ✗ SCAN GEWEIGERD: "Ongeldige QR code (HMAC mismatch)"
6. This proves the HMAC validation detected the tampering!

#### Scenario C: Tampered HMAC Signature

1. Change the HMAC field to a different value
2. Click "Wijzig Payload"
3. Log shows: "HMAC: abc123... → def456..."
4. Click "Scan Getamperde QR Code"
5. Result: ✗ SCAN GEWEIGERD: "Ongeldige QR code (HMAC mismatch)"

## Technical Details

### HTML Structure

```html
<div
  style="margin-top: 16px; padding-top: 16px; border-top: 2px solid #f0f0f0;"
>
  <h4>🧪 Test Tampering Detection</h4>
  <input id="qr-tamper-student-id" type="text" placeholder="studentId" />
  <input id="qr-tamper-hmac" type="text" placeholder="hmac" />
  <button onclick="tamperQrCode()">Wijzig Payload</button>
  <button onclick="simulateScan(true)">Scan Getamperde QR Code</button>
</div>
```

### JavaScript Functions

#### `generateQr()`

- Initializes `tamperedQrPayload = null`
- Populates the tampering fields with original values:
  ```javascript
  $("qr-tamper-student-id").value = data.studentId;
  $("qr-tamper-hmac").value = data.hmac;
  ```

#### `tamperQrCode()`

- Reads the modified values from the input fields
- Creates a `tamperedQrPayload` object with the new values
- Logs what was changed:
  ```javascript
  addLog("🔧 QR Code getampered:");
  addLog("  - Student ID: " + original + " → " + modified);
  addLog("  - HMAC: " + original + "... → " + modified + "...");
  ```
- Shows a warning message

#### `simulateScan(useTampered)`

- **When `false`** (green button): Uses original `currentQrPayload`
- **When `true`** (red button): Uses `tamperedQrPayload`
- Logs which payload is being scanned
- Sends payload to `/api/handshake/register` endpoint
- Server validates HMAC and rejects if it doesn't match

### Variables Tracked

```javascript
let currentQrPayload = null; // Original QR code payload
let tamperedQrPayload = null; // Modified QR code payload (if tampering applied)
let qrTimer = null; // Countdown timer
```

## Security Proof

This demo proves that:

- ✅ **HMAC validates data integrity**: Changing any part of the data produces an invalid HMAC
- ✅ **Tampering is immediately detected**: The server rejects modified QR codes
- ✅ **The application uses HMAC-SHA256**: All QR codes are signed with a cryptographic signature
- ✅ **Forging is impossible**: Without the secret key, you cannot create a valid HMAC for modified data

## Expected Behavior

### Valid QR Code Scan

```
--- SCAN SIMULATIE ---
Bedrijf scant QR code...
Payload: {"studentId":123,"timestamp":1715864400,"hmac":"0jlUHPy0...","expiresAt":1715864430}
✓ Handshake geregistreerd! ID: 1
```

### Tampered QR Code Scan

```
--- SCAN SIMULATIE ---
⚠️ Bedrijf scant GETAMPERDE QR code...
Originele payload: {"studentId":123,"timestamp":1715864400,"hmac":"0jlUHPy0...","expiresAt":1715864430}
Getamperde payload: {"studentId":999,"timestamp":1715864400,"hmac":"modified-hmac","expiresAt":1715864430}
✗ SCAN GEWEIGERD: Ongeldige QR code (HMAC mismatch)
```

## Files Modified

### [index.html](src/main/resources/static/index.html)

- Added tampering test UI section to QR display
- Added input fields for Student ID and HMAC
- Added "Wijzig Payload" button (yellow)
- Added "Scan Getamperde QR Code" button (red)
- Updated `generateQr()` to initialize fields
- Updated `simulateScan()` to accept parameter
- Added `tamperQrCode()` function
- Added `tamperedQrPayload` variable

## Testing Instructions

1. Start the application: `./gradlew bootRun`
2. Navigate to: `http://localhost:8080`
3. Create an account and register a passkey
4. Mark device as primary
5. Generate a QR code
6. **Test 1**: Click "Simuleer Scan door Bedrijf" → See success
7. **Test 2**: Modify Student ID → "Wijzig Payload" → "Scan Getamperde QR Code" → See rejection
8. **Test 3**: Generate new QR → Modify HMAC → Same result

## Key Insight

This tampering detection feature proves that:

> **HMAC makes it mathematically impossible to forge QR codes without the secret key.** Even changing a single digit in the Student ID requires recalculating the entire HMAC with the secret key, which an attacker doesn't have access to.

This is why QR codes in this application are secure against tampering - the HMAC acts as a cryptographic seal that proves authenticity.
