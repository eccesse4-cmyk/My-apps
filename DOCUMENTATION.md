# Ayati — Architecture, Sources & Release Guide

## Architecture (MVVM + Offline-First)
- **UI (Jetpack Compose + Material 3)**: Dynamic RTL/LTR (`LocalLayoutDirection`), trilingual (`ar`, `fr`, `en`), adaptive `NavigationBar` / `NavigationRail`, bundled local fonts (`Amiri`, `Scheherazade New`, `Cormorant Garamond`, `Plus Jakarta Sans`).
- **ViewModel (`AyatiViewModel`)**: Keyed by Firebase Auth `uid`, reactive `StateFlow` streams, split-timeout AI failover, and non-blocking coroutines.
- **Local Persistence (Room + DataStore)**:
  - `verses` (canonical text, Hafs Uthmani, Warsh, FR/EN translations, Tafsir Al-Muyassar, version metadata)
  - `memorization_progress` (SM-2 ease factor, interval, lapses, next review)
  - `bookmarks`, `validations` (human scholarly review logs), `offline_surahs`
- **Cloud Sync (Firebase Firestore + Google Sign-In via Credential Manager)**:
  - Owner-isolated rules under `/users/{userId}` (`progress`, `bookmarks`, `validations`) verified by `firestore.test.js`.
- **AI Pedagogical Aid (Firebase AI Logic + App Check)**:
  - `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with automatic failover to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`).
  - Visually and semantically separated from traditional Tafsir. Never invents Asbab al-Nuzul or certifies Tajwid.

## Verified Sources & Editions
- **Hafs Uthmani Text & Canonical Divisions (`juz`, `hizbQuarter`, `page`)**: AlQuran Cloud / Tanzil (`quran-uthmani`).
- **Warsh Text**: King Fahd Complex digital edition via `fawazahmed0/quran-api` (`ara-quranwarsh`).
- **French Translation**: Muhammad Hamidullah (`fr.hamidullah`).
- **English Translation**: Saheeh International (`en.sahih`).
- **Traditional Tafsir**: *At-Tafsir al-Muyassar*, King Fahd Glorious Quran Printing Complex (`ar.muyassar`).
- **Recitations (Hafs & Warsh)**: EveryAyah Authentic Recitation Archive (Alafasy, Al-Husary, Abdul Basit, Ibrahim Al-Dosary Warsh, Yassin Al-Jazaery Warsh, Abdul Basit Warsh).

## Verification & Honest Scope Limits
- **Bundled offline starter verses**: Surahs 1, 112, 113, and 114 are pre-seeded in Room for immediate offline launch; remaining surahs download automatically on open or via **Settings -> Download Juz 'Amma (78–114)**.
- **Maghribi Script**: Styled visually using `Scheherazade New` with explicit disclosure; full historic Maghribi orthography (distinct *fa/qaf* pointing) requires a dedicated verified Maghribi typeface font file.
- **Voice Recognition**: Uses Android's `SpeechRecognizer` when installed on device for conservative lexical checking only. Never certifies Tajwid.

## Generating a Signed Release APK / AAB
1. Create a release keystore (outside version control): `keytool -genkey -v -keystore my-upload-key.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000`.
2. Export environment variables `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD`.
3. Run `./gradlew :app:assembleRelease` (or `:app:bundleRelease` for Play Store).
4. Note: Register your release SHA-1 and SHA-256 in Firebase Console for Google Sign-In and configure reCAPTCHA Enterprise for release App Check.
