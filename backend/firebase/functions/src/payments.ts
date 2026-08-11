import { onCall, onRequest, HttpsError } from "firebase-functions/v2/https";
import { defineSecret } from "firebase-functions/params";
import { FieldValue } from "firebase-admin/firestore";
import { db, requireAuth } from "./shared";

const darajaConsumerKey = defineSecret("DARAJA_CONSUMER_KEY");
const darajaConsumerSecret = defineSecret("DARAJA_CONSUMER_SECRET");
const darajaShortcode = defineSecret("DARAJA_SHORTCODE");
const darajaPasskey = defineSecret("DARAJA_PASSKEY");
const darajaCallbackUrl = defineSecret("DARAJA_CALLBACK_URL");
const darajaCallbackSecret = defineSecret("DARAJA_CALLBACK_SECRET");

async function getDarajaToken(baseUrl: string, key: string, secret: string): Promise<string> {
  const creds = Buffer.from(`${key}:${secret}`).toString("base64");
  const res = await fetch(`${baseUrl}/oauth/v1/generate?grant_type=client_credentials`, {
    headers: { Authorization: `Basic ${creds}` },
  });
  const data = (await res.json()) as { access_token: string };
  return data.access_token;
}

function darajaTimestamp(): string {
  const d = new Date();
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${d.getFullYear()}${pad(d.getMonth() + 1)}${pad(d.getDate())}${pad(d.getHours())}${pad(d.getMinutes())}${pad(d.getSeconds())}`;
}

export const mpesaStkPush = onCall(
  { secrets: [darajaConsumerKey, darajaConsumerSecret, darajaShortcode, darajaPasskey, darajaCallbackUrl] },
  async (request) => {
    const uid = requireAuth(request);
    const { bookingId, amount, phoneNumber, type } = request.data;

    const bookingSnap = await db.doc(`bookings/${bookingId}`).get();
    if (!bookingSnap.exists) throw new HttpsError("not-found", "Booking not found");
    const booking = bookingSnap.data()!;
    if (booking.customerId !== uid) throw new HttpsError("permission-denied", "Only the customer can pay");

    const txnRef = db.collection("transactions").doc();
    await txnRef.set({
      bookingId, payerId: booking.customerId, payeeId: booking.workerId, type, method: "mpesa",
      amountCents: amount, currency: "KES", status: "pending",
      createdAt: FieldValue.serverTimestamp(), updatedAt: FieldValue.serverTimestamp(),
    });

    const baseUrl = "https://sandbox.safaricom.co.ke";
    const shortcode = darajaShortcode.value();
    const timestamp = darajaTimestamp();
    const password = Buffer.from(`${shortcode}${darajaPasskey.value()}${timestamp}`).toString("base64");
    const token = await getDarajaToken(baseUrl, darajaConsumerKey.value(), darajaConsumerSecret.value());

    const stkRes = await fetch(`${baseUrl}/mpesa/stkpush/v1/processrequest`, {
      method: "POST",
      headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        BusinessShortCode: shortcode, Password: password, Timestamp: timestamp,
        TransactionType: "CustomerPayBillOnline", Amount: Math.round(amount / 100),
        PartyA: phoneNumber, PartyB: shortcode, PhoneNumber: phoneNumber,
        CallBackURL: darajaCallbackUrl.value(), AccountReference: bookingId, TransactionDesc: `Emun booking ${bookingId}`,
      }),
    });
    const stkData = (await stkRes.json()) as { CheckoutRequestID?: string };
    if (!stkData.CheckoutRequestID) {
      await txnRef.update({ status: "failed", failureReason: "No CheckoutRequestID returned" });
      throw new HttpsError("unavailable", "Daraja STK push failed");
    }
    await txnRef.update({ mpesaCheckoutRequestId: stkData.CheckoutRequestID });
    return { transactionId: txnRef.id };
  },
);

export const mpesaCallback = onRequest({ secrets: [darajaCallbackSecret] }, async (req, res) => {
  if (req.query.token !== darajaCallbackSecret.value()) {
    res.status(404).send("Not found");
    return;
  }
  const stkCallback = req.body?.Body?.stkCallback;
  const checkoutRequestId = stkCallback?.CheckoutRequestID;
  if (!checkoutRequestId) { res.json({ ResultCode: 0, ResultDesc: "Accepted" }); return; }

  const snap = await db.collection("transactions").where("mpesaCheckoutRequestId", "==", checkoutRequestId).limit(1).get();
  if (snap.empty || snap.docs[0].data().status !== "pending") {
    res.json({ ResultCode: 0, ResultDesc: "Accepted" });
    return;
  }

  const ref = snap.docs[0].ref;
  if (stkCallback.ResultCode === 0) {
    const items = stkCallback.CallbackMetadata?.Item ?? [];
    const receipt = items.find((i: any) => i.Name === "MpesaReceiptNumber")?.Value;
    await ref.update({ status: "success", mpesaReceiptNumber: receipt ? String(receipt) : null, rawCallback: req.body, updatedAt: FieldValue.serverTimestamp() });
  } else {
    await ref.update({ status: "failed", failureReason: stkCallback.ResultDesc ?? "Payment failed", rawCallback: req.body, updatedAt: FieldValue.serverTimestamp() });
  }
  res.json({ ResultCode: 0, ResultDesc: "Accepted" });
});

export const markCashPaid = onCall(async (request) => {
  const uid = requireAuth(request);
  const { bookingId, amountCents } = request.data;
  const bookingSnap = await db.doc(`bookings/${bookingId}`).get();
  if (!bookingSnap.exists) throw new HttpsError("not-found", "Booking not found");
  const booking = bookingSnap.data()!;
  if (booking.workerId !== uid) throw new HttpsError("permission-denied", "Only the assigned worker can record cash payment");
  if (amountCents <= 0) throw new HttpsError("invalid-argument", "Amount must be greater than zero");

  const ref = await db.collection("transactions").add({
    bookingId, payerId: booking.customerId, payeeId: booking.workerId, type: "full", method: "cash",
    amountCents, currency: "KES", status: "success",
    createdAt: FieldValue.serverTimestamp(), updatedAt: FieldValue.serverTimestamp(),
  });
  return { transactionId: ref.id };
});
