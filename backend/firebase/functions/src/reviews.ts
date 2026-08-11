import { onCall, HttpsError } from "firebase-functions/v2/https";
import { onDocumentCreated } from "firebase-functions/v2/firestore";
import { FieldValue } from "firebase-admin/firestore";
import { db, requireAuth } from "./shared";

export const submitReview = onCall(async (request) => {
  const uid = requireAuth(request);
  const { bookingId, quality, communication, professionalism, value, punctuality, wouldHireAgain, comment } = request.data;

  const bookingSnap = await db.doc(`bookings/${bookingId}`).get();
  if (!bookingSnap.exists) throw new HttpsError("not-found", "Booking not found");
  const booking = bookingSnap.data()!;
  if (!["completed", "reviewed"].includes(booking.status)) {
    throw new HttpsError("failed-precondition", "Booking must be completed before it can be reviewed");
  }

  let direction: string, revieweeId: string;
  if (booking.customerId === uid) { direction = "customer_to_worker"; revieweeId = booking.workerId; }
  else if (booking.workerId === uid) { direction = "worker_to_customer"; revieweeId = booking.customerId; }
  else throw new HttpsError("permission-denied", "Not a participant of this booking");

  // Deterministic ID (see docs/DATABASE_SCHEMA.md `reviews`) makes a
  // duplicate submission a harmless overwrite instead of a second document.
  const reviewRef = db.doc(`reviews/${bookingId}_${direction}`);
  await reviewRef.set({
    bookingId, reviewerId: uid, revieweeId, direction,
    quality, communication, professionalism, value, punctuality,
    wouldHireAgain: wouldHireAgain ?? null, comment: comment ?? null, photoUrls: [],
    status: "visible", createdAt: FieldValue.serverTimestamp(),
  });

  if (direction === "customer_to_worker" && booking.status === "completed") {
    await bookingSnap.ref.update({ status: "reviewed", updatedAt: FieldValue.serverTimestamp() });
    await bookingSnap.ref.collection("statusHistory").add({
      fromStatus: "completed", toStatus: "reviewed", actorId: uid,
      reason: "customer submitted review", createdAt: FieldValue.serverTimestamp(),
    });
  }
  return { ok: true };
});

// Firestore trigger — recomputes the worker's denormalized rating fields,
// the same role fn_transition_booking's Postgres trigger played.
export const onReviewCreate = onDocumentCreated("reviews/{reviewId}", async (event) => {
  const review = event.data?.data();
  if (!review || review.direction !== "customer_to_worker" || review.status !== "visible") return;

  const workerRef = db.doc(`workerProfiles/${review.revieweeId}`);
  const reviewsSnap = await db.collection("reviews")
    .where("revieweeId", "==", review.revieweeId)
    .where("direction", "==", "customer_to_worker")
    .where("status", "==", "visible")
    .get();

  const scores = reviewsSnap.docs.map((d) => {
    const r = d.data();
    return (r.quality + r.communication + r.professionalism + r.value + r.punctuality) / 5;
  });
  const ratingAvg = scores.length ? Math.round((scores.reduce((a, b) => a + b, 0) / scores.length) * 100) / 100 : 0;

  const completedSnap = await db.collection("bookings")
    .where("workerId", "==", review.revieweeId)
    .where("status", "in", ["completed", "reviewed"])
    .get();

  await workerRef.update({
    ratingAvg, ratingCount: scores.length, completedJobsCount: completedSnap.size,
    updatedAt: FieldValue.serverTimestamp(),
  });
});
