// POST /functions/v1/mpesa-stk-push
// { bookingId, amount, phoneNumber, type: 'deposit' | 'balance' | 'full' }
// Initiates a Safaricom Daraja STK push and records a pending transaction.
// See docs/API_SPEC.md §4.1 and docs/ARCHITECTURE.md §3.5.

import { z } from "https://esm.sh/zod@3.23.8";
import { handlePreflight } from "../_shared/cors.ts";
import { errorResponse, jsonResponse, FunctionError } from "../_shared/errors.ts";
import { supabaseAdmin, supabaseAsCaller } from "../_shared/supabaseAdmin.ts";

const requestSchema = z.object({
  bookingId: z.string().uuid(),
  amount: z.number().int().positive(),
  phoneNumber: z.string().regex(/^2547\d{8}$/, "phoneNumber must be E.164 without the leading +, e.g. 2547XXXXXXXX"),
  type: z.enum(["deposit", "balance", "full"]),
});

async function getDarajaAccessToken(): Promise<string> {
  const baseUrl = Deno.env.get("DARAJA_BASE_URL") ?? "https://sandbox.safaricom.co.ke";
  const consumerKey = Deno.env.get("DARAJA_CONSUMER_KEY");
  const consumerSecret = Deno.env.get("DARAJA_CONSUMER_SECRET");
  if (!consumerKey || !consumerSecret) {
    throw new FunctionError("INTERNAL", "Daraja credentials not configured");
  }

  const credentials = btoa(`${consumerKey}:${consumerSecret}`);
  const res = await fetch(`${baseUrl}/oauth/v1/generate?grant_type=client_credentials`, {
    headers: { Authorization: `Basic ${credentials}` },
  });
  if (!res.ok) {
    throw new FunctionError("PAYMENT_PROVIDER_ERROR", "Failed to obtain Daraja access token");
  }
  const data = await res.json();
  return data.access_token as string;
}

function darajaTimestamp(): string {
  const now = new Date();
  const pad = (n: number) => String(n).padStart(2, "0");
  return (
    now.getFullYear().toString() +
    pad(now.getMonth() + 1) +
    pad(now.getDate()) +
    pad(now.getHours()) +
    pad(now.getMinutes()) +
    pad(now.getSeconds())
  );
}

Deno.serve(async (req) => {
  const preflight = handlePreflight(req);
  if (preflight) return preflight;

  try {
    if (req.method !== "POST") {
      throw new FunctionError("VALIDATION_ERROR", "Only POST is supported");
    }

    const callerClient = supabaseAsCaller(req);
    const {
      data: { user },
    } = await callerClient.auth.getUser();
    if (!user) {
      throw new FunctionError("UNAUTHENTICATED", "Missing or invalid session");
    }

    const parsed = requestSchema.safeParse(await req.json());
    if (!parsed.success) {
      throw new FunctionError("VALIDATION_ERROR", "Invalid request body", parsed.error.flatten());
    }
    const { bookingId, amount, phoneNumber, type } = parsed.data;

    const admin = supabaseAdmin();

    const { data: booking, error: bookingError } = await admin
      .from("bookings")
      .select("id, customer_id, worker_id")
      .eq("id", bookingId)
      .single();
    if (bookingError || !booking) {
      throw new FunctionError("VALIDATION_ERROR", "Booking not found");
    }
    if (booking.customer_id !== user.id) {
      throw new FunctionError("FORBIDDEN", "Only the customer on this booking can pay for it");
    }

    const { data: txn, error: txnError } = await admin
      .from("transactions")
      .insert({
        booking_id: bookingId,
        payer_id: booking.customer_id,
        payee_id: booking.worker_id,
        type,
        method: "mpesa",
        amount_cents: amount,
        status: "pending",
      })
      .select()
      .single();
    if (txnError || !txn) {
      throw new FunctionError("INTERNAL", "Failed to create transaction record");
    }

    const shortcode = Deno.env.get("DARAJA_SHORTCODE");
    const passkey = Deno.env.get("DARAJA_PASSKEY");
    const callbackUrl = Deno.env.get("DARAJA_CALLBACK_URL"); // https://<project>.supabase.co/functions/v1/mpesa-callback
    if (!shortcode || !passkey || !callbackUrl) {
      throw new FunctionError("INTERNAL", "Daraja shortcode/passkey/callback URL not configured");
    }

    const timestamp = darajaTimestamp();
    const password = btoa(`${shortcode}${passkey}${timestamp}`);
    const accessToken = await getDarajaAccessToken();
    const baseUrl = Deno.env.get("DARAJA_BASE_URL") ?? "https://sandbox.safaricom.co.ke";

    const stkRes = await fetch(`${baseUrl}/mpesa/stkpush/v1/processrequest`, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${accessToken}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        BusinessShortCode: shortcode,
        Password: password,
        Timestamp: timestamp,
        TransactionType: "CustomerPayBillOnline",
        Amount: Math.round(amount / 100), // amount_cents -> whole KES shillings
        PartyA: phoneNumber,
        PartyB: shortcode,
        PhoneNumber: phoneNumber,
        CallBackURL: callbackUrl,
        AccountReference: bookingId,
        TransactionDesc: `Emun booking ${bookingId}`,
      }),
    });

    if (!stkRes.ok) {
      await admin.from("transactions").update({ status: "failed", failure_reason: "STK push request failed" }).eq("id", txn.id);
      throw new FunctionError("PAYMENT_PROVIDER_ERROR", "Daraja STK push request failed");
    }

    const stkData = await stkRes.json();
    const checkoutRequestId = stkData.CheckoutRequestID as string | undefined;
    if (!checkoutRequestId) {
      await admin.from("transactions").update({ status: "failed", failure_reason: "No CheckoutRequestID returned" }).eq("id", txn.id);
      throw new FunctionError("PAYMENT_PROVIDER_ERROR", "Daraja did not return a CheckoutRequestID");
    }

    await admin
      .from("transactions")
      .update({ mpesa_checkout_request_id: checkoutRequestId })
      .eq("id", txn.id);

    return jsonResponse({ transactionId: txn.id }, 202);
  } catch (err) {
    return errorResponse(err);
  }
});
