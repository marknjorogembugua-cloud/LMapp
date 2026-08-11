import { onCall, HttpsError } from "firebase-functions/v2/https";
import { FieldValue } from "firebase-admin/firestore";
import { db, requireAuth } from "./shared";

export const getOrCreateConversation = onCall(async (request) => {
  const uid = requireAuth(request);
  const { bookingId } = request.data as { bookingId: string };

  const bookingSnap = await db.doc(`bookings/${bookingId}`).get();
  if (!bookingSnap.exists) throw new HttpsError("not-found", "Booking not found");
  const booking = bookingSnap.data()!;
  if (booking.customerId !== uid && booking.workerId !== uid) {
    throw new HttpsError("permission-denied", "Not a participant of this booking");
  }

  // Deterministic ID makes this idempotent without a query — see
  // docs/DATABASE_SCHEMA.md chatConversations.
  const ref = db.doc(`chatConversations/booking_${bookingId}`);
  const snap = await ref.get();
  if (!snap.exists) {
    const [customer, worker] = await Promise.all([
      db.doc(`users/${booking.customerId}`).get(),
      db.doc(`workerProfiles/${booking.workerId}`).get(),
    ]);
    await ref.set({
      bookingId, customerId: booking.customerId, workerId: booking.workerId,
      counterpartCustomerName: customer.data()?.fullName ?? null,
      counterpartCustomerAvatarUrl: customer.data()?.avatarUrl ?? null,
      counterpartWorkerName: worker.data()?.fullName ?? null,
      counterpartWorkerAvatarUrl: worker.data()?.avatarUrl ?? null,
      createdAt: FieldValue.serverTimestamp(),
    });
  }
  return { conversationId: ref.id };
});
