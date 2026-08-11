import { onCall, HttpsError } from "firebase-functions/v2/https";
import { FieldValue } from "firebase-admin/firestore";
import { db, requireAuth, isAdmin, ALLOWED_TRANSITIONS, BookingStatus } from "./shared";

export const transitionBooking = onCall(async (request) => {
  const uid = requireAuth(request);
  const { bookingId, newStatus, reason } = request.data as {
    bookingId: string; newStatus: BookingStatus; reason?: string;
  };

  return db.runTransaction(async (tx) => {
    const ref = db.doc(`bookings/${bookingId}`);
    const snap = await tx.get(ref);
    if (!snap.exists) throw new HttpsError("not-found", "Booking not found");
    const booking = snap.data()!;

    const admin = await isAdmin(uid);
    const isParticipant = booking.customerId === uid || booking.workerId === uid;
    if (!isParticipant && !admin) throw new HttpsError("permission-denied", "Not a participant");

    const allowed = ALLOWED_TRANSITIONS[booking.status]?.includes(newStatus);
    if (!allowed) throw new HttpsError("failed-precondition", `Cannot go from ${booking.status} to ${newStatus}`);

    tx.update(ref, {
      status: newStatus,
      updatedAt: FieldValue.serverTimestamp(),
      ...(newStatus === "cancelled" ? { cancelledBy: uid, cancelReason: reason ?? null } : {}),
    });
    tx.set(ref.collection("statusHistory").doc(), {
      fromStatus: booking.status, toStatus: newStatus, actorId: uid, reason: reason ?? null,
      createdAt: FieldValue.serverTimestamp(),
    });
    return { ok: true };
  });
});

export const counterBooking = onCall(async (request) => {
  const uid = requireAuth(request);
  const { bookingId, priceCents, scheduledAt } = request.data as {
    bookingId: string; priceCents: number; scheduledAt?: string;
  };
  if (priceCents <= 0) throw new HttpsError("invalid-argument", "Price must be greater than zero");

  const ref = db.doc(`bookings/${bookingId}`);
  const snap = await ref.get();
  if (!snap.exists) throw new HttpsError("not-found", "Booking not found");
  const booking = snap.data()!;
  if (booking.workerId !== uid) throw new HttpsError("permission-denied", "Only the assigned worker can counter-offer");
  if (!["requested", "countered"].includes(booking.status)) {
    throw new HttpsError("failed-precondition", `Cannot counter a booking in status ${booking.status}`);
  }

  await ref.update({
    status: "countered",
    agreedPriceCents: priceCents,
    ...(scheduledAt ? { scheduledAt: new Date(scheduledAt) } : {}),
    updatedAt: FieldValue.serverTimestamp(),
  });
  await ref.collection("statusHistory").add({
    fromStatus: "requested", toStatus: "countered", actorId: uid,
    reason: `counter-offer: ${priceCents} cents`, createdAt: FieldValue.serverTimestamp(),
  });
  return { ok: true };
});

export const acceptCounter = onCall(async (request) => {
  const uid = requireAuth(request);
  const { bookingId } = request.data as { bookingId: string };
  const ref = db.doc(`bookings/${bookingId}`);
  const snap = await ref.get();
  if (!snap.exists) throw new HttpsError("not-found", "Booking not found");
  if (snap.data()!.customerId !== uid) throw new HttpsError("permission-denied", "Only the customer can accept");

  await ref.update({ status: "confirmed", updatedAt: FieldValue.serverTimestamp() });
  await ref.collection("statusHistory").add({
    fromStatus: "countered", toStatus: "confirmed", actorId: uid,
    reason: "customer accepted counter-offer", createdAt: FieldValue.serverTimestamp(),
  });
  return { ok: true };
});
