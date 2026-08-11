# Emun — Android app

Native Android (Kotlin, Jetpack Compose, Material 3) client — see [`../docs/ARCHITECTURE.md`](../docs/ARCHITECTURE.md) §2 for the full architecture rationale. Backend is **Firebase** (Firestore/Cloud Functions/Auth/Storage) — see `../backend/firebase/README.md`; the project briefly used Supabase before this, see `../backend/supabase/README.md` if you're wondering about the leftover folder.

## Status

All 15 modules from `../docs/ARCHITECTURE.md` §2.2's folder list are built end to end (`domain` → `data` → `presentation`) against Firebase. The bottom-nav shell (`app/navigation/MainScaffold.kt`) wires all of them together behind the auth flow.

This is a complete first pass, not a polished/tested build — see the caveats below before treating any of it as verified. **The backend TypeScript (`backend/firebase/functions`) has been type-checked and compiles clean** — that's a real, confirmed result, not a guess. The Kotlin/Android side has not been compiled anywhere in this process (no Android SDK/Gradle available) — treat it accordingly.

## Before you open this in Android Studio

1. **Gradle wrapper jar is missing.** `gradlew`/`gradlew.bat` exist but `gradle/wrapper/gradle-wrapper.jar` doesn't (binary, needs network to fetch). Run `gradle wrapper --gradle-version 8.9` once, or just open in Android Studio and let it regenerate.
2. **Dependency versions in `gradle/libs.versions.toml` are reasonable starting points, not verified-current.** Bump to latest-stable on first sync.
3. **Firebase Android SDK API surface is unverified** — written without the BoM resolved. `core/network/FirebaseModule.kt` has the consolidated caveat comment (grep "standing caveat"); the two specific things to double-check first are `FirebaseFunctions.getHttpsCallable(...).call(...)`'s result typing and `Filter.or(...)` on Firestore queries.
4. **No `google-services.json`.** Every Firebase-backed feature (all of them) needs this at `app/google-services.json` — see `../backend/firebase/README.md`. The `google-services` Gradle plugin now **fails the build** without it (unlike the earlier Supabase-era setup, where Firebase was push-only and optional).
5. **No Google Maps API key.** `feature/map` needs `MAPS_API_KEY` in `~/.gradle/gradle.properties` (see `gradle.properties.local.example`).
6. **No Daraja (M-Pesa) sandbox credentials** — backend-side, see `../backend/firebase/README.md`.
7. **Launcher icon assets are real, rasterized PNGs**, generated from `../design/*.svg` — these should render correctly as-is.

## What's deliberately simplified

- **Search pagination**: `searchWorkers` doesn't support a real offset/cursor yet — `feature/search`'s "load more" re-requests the same first page. Flagged inline in `SearchRepositoryImpl`.
- **Review author name/avatar**: not denormalized onto `reviews` documents yet, so `feature/reviews` shows a generic "Customer" label instead of the real reviewer's name.
- **Offline writes**: booking creation and chat messages queue through `core/storage/sync/` (Room + WorkManager); most other reads lean on Firestore's own offline cache instead of a hand-rolled one — see `../docs/ARCHITECTURE.md` §2.5.
- **Category picker**: `feature/profileworker`'s edit screen preserves whatever category is already set rather than exposing a picker UI.
- **Portfolio/certificate upload UI**: data model + Storage rules exist, no upload screen yet beyond ID/selfie verification.

## Running

```bash
cd backend/firebase && firebase emulators:start   # local Firebase stack must be up first
cd ../../mobile
./gradlew assembleDebug                            # after the Gradle wrapper exists (see above)
```

## Design assets

`../design/` has the source SVGs (icon, wordmark) — see `../design/wordmark.svg` for the canonical lockup and brand color values, which `app/theme/Color.kt` mirrors.
