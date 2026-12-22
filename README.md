# GigByCity

[![Download for Android](assets/download-android.svg)](https://xpz4y.github.io/gigbycity-app/)

GigByCity is a lightweight native Android app for discovering local events, carrying offline QR entry passes, and hosting gigs directly from your phone.

## Purpose
Replace slow, heavy web event platforms with one lean, fast Android client connected directly to the unified GigByCity Rust backend (`gigbycity-rust`).

## Who Uses It
- **Fans (`user`):** Discover upcoming gigs, filter by category or weekend, book free or paid passes (Razorpay checkout), post comments, and keep QR passes cached offline for venue entry.
- **Artists (`artist`):** Browse events accepting line-up submissions and apply directly from the event page.
- **Organizers (`organizer`):** Create and edit events (including cover image uploads up to 5 MB), inspect redacted guest lists, and verify tickets with camera or manual QR check-in.

## Download & Compatibility
- **Download Page:** https://xpz4y.github.io/gigbycity-app/
- **Direct APK:** https://xpz4y.github.io/gigbycity-app/gigbycity-latest.apk
- **Latest GitHub Release:** https://github.com/XPZ4Y/gigbycity-app/releases/latest
- **Android Version:** **Android 6.0+ (API 23)**, signed with both **v1 (JAR)** and **v2** APK signature schemes.
- **Theme:** Platinum & Crimson with **Light Mode default** and a Dark Mode toggle in Profile.

## Technical Overview
- Built with pure **Java** and **Gradle** (zero Kotlin or Compose bloat).
- Minimal runtime dependencies: `com.google.zxing:core:3.5.3` (QR rendering/scanning) and `com.google.android.gms:play-services-auth:21.2.0` (Google Sign-In using `GET /api/auth/config` + `POST /api/auth/google`).
- Strict HTTPS-only networking (`usesCleartextTraffic="false"`).
- Canonical ticket wallet backed only by `GET /api/tickets/my-tickets` with offline `SharedPreferences` caching.

## Automated Builds & Signing
All compilation, unit tests, backend `/health` verification, APK signing, GitHub Release publishing, and GitHub Pages deployments run in **GitHub Actions** (`.github/workflows/android-pages.yml`).

Required repository **Secrets**:
- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

Required repository **Variables**:
- `BACKEND_URL` (HTTPS URL of `gigbycity-rust`, no trailing slash)
- `RELEASE_REPO` *(optional, defaults to current repository)*
