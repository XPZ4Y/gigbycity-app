# GigByCity App

Lean pure-Java Android client for `gigbycity-rust` supporting **Android 6.0+ (`minSdk 23`)**.

## Features
- Platinum & Crimson UI with **Light Mode default** and Dark Mode toggle.
- Role-aware experience for **Fan (`user`)**, **Artist**, and **Organizer**.
- Event feed with search, category pills, weekend strip, and ticket-stub cards.
- Event detail view with ticket tiers, quantity 1–10, free join, Razorpay WebView checkout, rules, comments, and artist applications.
- Canonical offline-cached **My Passes** wallet (`GET /api/tickets/my-tickets`) with ZXing QR codes (`<eventId>-<ticketId>`).
- Organizer Console (`?mine=true&limit=100`), event create/edit/delete, redacted guest list, and camera/manual QR check-in scanner (`POST /api/events/checkin`).
- Mobile-first GitHub Pages download site serving `gigbycity-latest.apk` and `meta.json`.

## CI/CD & Signing
All builds and unit tests run remotely in GitHub Actions (`.github/workflows/android-pages.yml`).
Required GitHub Actions Secrets:
- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

Required GitHub Actions Variables:
- `BACKEND_URL` (HTTPS URL without trailing slash)
- `RELEASE_REPO` (optional override for public latest-release polling)
