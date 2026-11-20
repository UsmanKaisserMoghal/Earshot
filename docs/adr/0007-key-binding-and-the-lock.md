# 0007 -- The database key is device-bound, and the biometric lock is a screen

**Status:** accepted
**Date:** 2026-11-20

## Context

Hard rule 7 says one encrypted store with its key in the Keystore, and the architecture adds a
"biometric gate on open". There are two ways to build that gate and they are not equivalent.

- **Auth-bound key** (`setUserAuthenticationRequired(true)`): the Keystore refuses to release the
  key without a recent biometric. Strongest at rest. But the notification listener and the SMS
  receiver run while the phone is locked and nobody is there to authenticate, so they could not
  open the database. Capture would stop whenever the app was not in the foreground, which is
  always.
- **Device-bound key, UI lock**: the key is usable by the app after the first unlock following a
  boot. The biometric prompt guards the activity, not the key.

A second, smaller trap sits beside it. SQLCipher derives its key from a passphrase with 256,000
rounds of PBKDF2 by default. That cost is paid on every open, in every process start, including
the cold start of the listener. It buys nothing when the key is already 256 random bits.

## Decision

1. **The database key is 32 random bytes from `SecureRandom`, generated on first run.** It is
   wrapped by an AES-256-GCM Keystore key and the wrapped blob is stored in the app's private
   files. The wrapping key is created **without** `setUserAuthenticationRequired` and
   **without** `setUnlockedDeviceRequired`. StrongBox is requested and falls back to the TEE.
2. **SQLCipher is opened with the raw key** (the `x'<64 hex>'` form, or the byte-array
   equivalent), so key derivation is skipped. The build asserts the raw form at open and fails
   loudly otherwise, because a malformed raw key silently falls back to derivation.
3. **The biometric lock is a UI gate.** `BiometricPrompt` (class 3, device credential fallback)
   guards the activity on cold start and after a configurable idle period. `FLAG_SECURE` is set
   on every window. Capture, parsing and the Wallet feed run without it.
4. **The wrapped key blob is the only thing outside the database**, and it is ciphertext. This
   is the single, named exception to "no secret outside it"; nothing else may join it.
5. **Uninstall destroys the key and therefore the data.** This is intended (it is what "a
   reinstall loses it" in M1 verifies) and it is why the encrypted archive export, protected by
   a user passphrase, exists from the first ledger milestone. An APK update signed with the same
   certificate keeps the key; one signed with a different certificate cannot be installed over
   the top. See `11-build-protocol.md` on signing.
6. **Before first unlock after a reboot** neither the key nor the app's storage is available and
   no capture happens. Recovery is by sweep: the SMS provider on `USER_UNLOCKED` and at launch,
   and `getActiveNotifications()` when the listener connects.

## Consequences

Good: capture works with the phone locked in a pocket, which is the only condition it ever runs
in. Cold start does not pay for key stretching.

Costly: an attacker with a rooted, unlocked-since-boot device and code execution as the app can
read the database. That attacker already has the live notifications. The lock protects against
the realistic threat (someone holding the unlocked phone), and device encryption protects the
powered-off case.

Accepted: no per-open biometric binding of the data. If a stronger posture is ever wanted, the
route is a sealed inbox (capture encrypts to a public key; only an authenticated session can
decrypt), and it would be a new ADR.
