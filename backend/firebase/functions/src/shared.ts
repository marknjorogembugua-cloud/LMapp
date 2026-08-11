import { initializeApp } from "firebase-admin/app";
import { getFirestore } from "firebase-admin/firestore";
import { getAuth } from "firebase-admin/auth";
import { getMessaging } from "firebase-admin/messaging";
import { HttpsError } from "firebase-functions/v2/https";
import type { CallableRequest } from "firebase-functions/v2/https";

initializeApp();
export const db = getFirestore();
export const auth = getAuth();
export const messaging = getMessaging();

export function requireAuth(request: CallableRequest): string {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in required");
  return request.auth.uid;
}

export async function isAdmin(uid: string): Promise<boolean> {
  const snap = await db.doc(`users/${uid}`).get();
  return snap.data()?.role === "admin";
}

// Postgres booking_status enum, unchanged from the Supabase design.
export const BOOKING_STATUSES = [
  "requested", "countered", "confirmed", "in_progress",
  "completed", "reviewed", "declined", "cancelled", "disputed",
] as const;
export type BookingStatus = (typeof BOOKING_STATUSES)[number];

// [fromStatus, toStatus] pairs allowed by transitionBooking — mirrors
// fn_transition_booking's CASE statement from the Postgres/Supabase version.
export const ALLOWED_TRANSITIONS: Record<string, BookingStatus[]> = {
  requested: ["confirmed", "declined", "cancelled"],
  countered: ["confirmed", "cancelled"],
  confirmed: ["in_progress", "cancelled", "disputed"],
  in_progress: ["completed", "disputed"],
  completed: ["reviewed"],
  disputed: ["completed", "cancelled"],
};
