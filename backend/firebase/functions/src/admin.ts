import { onCall, HttpsError } from "firebase-functions/v2/https";
import { FieldValue } from "firebase-admin/firestore";
import { db, requireAuth, isAdmin } from "./shared";

async function writeAudit(actorId: string, action: string, targetType: string, targetId: string, before: any, after: any) {
  await db.collection("auditLogs").add({
    actorId, action, targetType, targetId, beforeState: before ?? null, afterState: after ?? null,
    createdAt: FieldValue.serverTimestamp(),
  });
}

// Multiplexed by `action` — one audited chokepoint for every privileged
// mutation, same reasoning as the Supabase admin-actions Edge Function.
export const adminActions = onCall(async (request) => {
  const uid = requireAuth(request);
  if (!(await isAdmin(uid))) throw new HttpsError("permission-denied", "Admin only");

  const { action, ...params } = request.data as { action: string; [key: string]: any };

  switch (action) {
    case "approve_verification": {
      const ref = db.doc(`verificationRequests/${params.requestId}`);
      const snap = await ref.get();
      await ref.update({ status: "approved", reviewerId: uid, reviewedAt: FieldValue.serverTimestamp() });
      await db.doc(`workerProfiles/${snap.data()!.workerId}`).update({ verificationStatus: "approved", verificationTier: 1 });
      await writeAudit(uid, action, "verificationRequests", params.requestId, snap.data(), { status: "approved" });
      return { ok: true };
    }
    case "reject_verification": {
      const ref = db.doc(`verificationRequests/${params.requestId}`);
      await ref.update({ status: "rejected", reviewerId: uid, rejectReason: params.reason, reviewedAt: FieldValue.serverTimestamp() });
      await writeAudit(uid, action, "verificationRequests", params.requestId, null, { status: "rejected", reason: params.reason });
      return { ok: true };
    }
    case "suspend_user": {
      await db.doc(`users/${params.userId}`).update({ status: "suspended" });
      await writeAudit(uid, action, "users", params.userId, null, { status: "suspended", reason: params.reason });
      return { ok: true };
    }
    case "reinstate_user": {
      await db.doc(`users/${params.userId}`).update({ status: "active" });
      await writeAudit(uid, action, "users", params.userId, null, { status: "active" });
      return { ok: true };
    }
    case "hide_review": {
      await db.doc(`reviews/${params.reviewId}`).update({ status: "hidden", moderatedBy: uid, moderationReason: params.reason });
      await writeAudit(uid, action, "reviews", params.reviewId, null, { status: "hidden" });
      return { ok: true };
    }
    case "feature_worker": {
      await db.doc(`workerProfiles/${params.workerId}`).update({ isFeatured: true });
      await writeAudit(uid, action, "workerProfiles", params.workerId, null, { isFeatured: true });
      return { ok: true };
    }
    case "resolve_dispute": {
      await db.doc(`disputes/${params.disputeId}`).update({
        status: "resolved", resolution: params.resolution, resolvedBy: uid, resolvedAt: FieldValue.serverTimestamp(),
      });
      await writeAudit(uid, action, "disputes", params.disputeId, null, { status: "resolved" });
      return { ok: true };
    }
    case "refund_payment": {
      const ref = await db.collection("transactions").add({
        bookingId: params.bookingId, payerId: params.payeeId, payeeId: params.payerId,
        type: "refund", method: params.method, amountCents: -Math.abs(params.amountCents),
        currency: "KES", status: "success", createdAt: FieldValue.serverTimestamp(), updatedAt: FieldValue.serverTimestamp(),
      });
      await writeAudit(uid, action, "transactions", ref.id, null, { refund: params.amountCents, reason: params.reason });
      return { ok: true, transactionId: ref.id };
    }
    default:
      throw new HttpsError("invalid-argument", `Unknown action: ${action}`);
  }
});
