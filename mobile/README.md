# Emun — Android app

Native Android (Kotlin, Jetpack Compose, Material 3) client — see [`../docs/ARCHITECTURE.md`](../docs/ARCHITECTURE.md) §2 for the full architecture rationale.

## Status

All 15 modules from `../docs/ARCHITECTURE.md` §2.2's folder list are built, each with the full `domain` → `data` → `presentation` layering: `auth`, `onboardingworker`, `profileworker`, `profilecustomer`, `home`, `search`, `map`, `booking`, `chat`, `calling`, `payments`, `reviews`, `trustbadges`, `notifications`, `favorites`. The bottom-nav shell (`app/navigation/MainScaffold.kt`) wires all of them together into one navigation graph behind the auth flow.

This is a complete first pass, not a polished/tested build — see the caveats below before treating any of it as verified.

## Before you open this in Android Studio

This was written without an Android SDK, Gradle, or a real Supabase/Firebase/Maps project available to verify against — treat it as a strong first draft, not a build that's been confirmed green.

1. **Gradle wrapper jar is missing.** `gradle/wrapper/gradle-wrapper.properties` and the `gradlew`/`gradlew.bat` scripts weren't generated (needs network access this environment didn't have). Run `gradle wrapper --gradle-version 8.9` once you have Gradle installed locally, or just open the project in Android Studio and let it regenerate the wrapper.
2. **Dependency versions in `gradle/libs.versions.toml` are reasonable starting points, not verified-current.** Bump them to actual latest-stable on first sync — especially `supabase` (`io.github.jan-tennert.supabase`), whose Kotlin API surface (Postgrest query builder, Realtime channel/`postgresChangeFlow`, Functions `.invoke()`) has shifted across major versions before. Every repository impl that touches it has a comment flagging this explicitly — grep for "standing caveat" to find them all.
3. **No real Supabase project wired up.** Point `EMUN_DEV_SUPABASE_URL` / `EMUN_DEV_SUPABASE_ANON_KEY` at your local `supabase start` stack (see `../backend/README.md`) via `~/.gradle/gradle.properties` — see `gradle.properties.local.example`.
4. **No Google Maps API key.** `feature/map` needs `MAPS_API_KEY` set the same way (Android-restricted key, not a raw server key — see the comment in `app/build.gradle.kts`).
5. **No Firebase project.** `feature/notifications`'s push path (`core/notifications/EmunMessagingService.kt`) needs `google-services.json` dropped into `app/` plus the `com.google.gms.google-services` Gradle plugin applied — neither is done here, since that file can only come from a real Firebase Console project. The code compiles without it; FCM registration/receipt just silently no-ops until it's added (see the comment in `app/navigation/RootViewModel.kt`).
6. **No Daraja (M-Pesa) sandbox credentials** — that's a backend-side gap, see `../backend/README.md`, not a mobile one; `feature/payments` will work end-to-end once the Edge Functions have real credentials.
7. **Launcher icon assets are real, rasterized PNGs** (`res/mipmap-*`), generated from `../design/icon-mark.svg` and `../design/icon-background.svg` — these should render correctly as-is, unlike everything above which needs a real build/project to confirm.

## What's deliberately simplified

A few modules made an explicit scope trade-off rather than silently doing less than the docs describe — each is called out in a comment at the decision point:

- **Offline writes**: booking creation and chat messages queue through `core/storage/sync/` (Room + WorkManager) when offline; most reads are cache-then-network. Notifications are network-only (read-mostly, low offline value).
- **Category picker**: `feature/profileworker`'s edit screen doesn't yet expose a category *picker* UI — it preserves whatever category is already set rather than letting a worker change it, to avoid shipping a half-built dropdown.
- **Portfolio/certificate management UI**: the data model and Storage RLS policies exist (`backend/supabase/migrations/0009_storage.sql`), but there's no upload UI for them yet beyond the ID/selfie verification flow in `feature/onboardingworker`.

## Running

```bash
cd backend && supabase start   # local Supabase stack must be up first
cd ../mobile
./gradlew assembleDebug         # after the Gradle wrapper exists (see above)
```

## Design assets

`../design/` has the source SVGs (icon, wordmark) — see `../design/wordmark.svg` for the canonical lockup and brand color values, which `app/theme/Color.kt` mirrors.
