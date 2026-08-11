# Emun backend (Firebase)

Replaces `backend/supabase/` (left in place, unused — see its own README). See [`../../docs/ARCHITECTURE.md`](../../docs/ARCHITECTURE.md) §3.

## Setup

```bash
npm install -g firebase-tools
firebase login
cd backend/firebase
firebase use --add          # pick/create your Firebase project, alias it "default"
cd functions && npm install
```

## Local dev

```bash
firebase emulators:start    # Firestore, Auth, Functions, Storage — from backend/firebase/
```

## Secrets (Daraja)

```bash
firebase functions:secrets:set DARAJA_CONSUMER_KEY
firebase functions:secrets:set DARAJA_CONSUMER_SECRET
firebase functions:secrets:set DARAJA_SHORTCODE
firebase functions:secrets:set DARAJA_PASSKEY
firebase functions:secrets:set DARAJA_CALLBACK_URL
firebase functions:secrets:set DARAJA_CALLBACK_SECRET
```

## Deploy

```bash
firebase deploy --only firestore:rules,firestore:indexes,storage,functions
```

## Mobile app config

Download `google-services.json` from the Firebase console (Project settings → your Android app, package `co.ke.emun`) and place it at `mobile/app/google-services.json` — required for the app to build once the `google-services` Gradle plugin is applied (see `mobile/README.md`).
