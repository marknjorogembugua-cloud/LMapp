import * as functionsV1 from "firebase-functions/v1";
import { db } from "./shared";

// v1 (non-blocking) trigger, not v2's beforeUserCreated: role/fullName
// aren't known yet at this point (Firebase phone auth has no client-supplied
// signup-metadata field the way Supabase's did) — this just seeds a
// placeholder doc. The Android app fills in the real role/fullName right
// after sign-in via a direct Firestore update (allowed by firestore.rules'
// "isSelf" update rule), see feature/auth's AuthRepositoryImpl.
export const onUserCreate = functionsV1.auth.user().onCreate(async (user) => {
  await db.doc(`users/${user.uid}`).set({
    role: "customer",
    phoneNumber: user.phoneNumber ?? null,
    email: user.email ?? null,
    fullName: user.displayName ?? "New User",
    avatarUrl: user.photoURL ?? null,
    status: "active",
    createdAt: new Date(),
    updatedAt: new Date(),
  });
});
