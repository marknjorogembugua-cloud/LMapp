// POST /functions/v1/mpesa-callback?token=<DARAJA_CALLBACK_SECRET>
// Public webhook (Daraja calls this directly — no Supabase session). Daraja
// doesn't sign callbacks, so a shared secret embedded in the callback URL
// (configured as DARAJA_CALLBACK_URL when initiating the STK push) is the
// authenticity check — see docs/ARCHITECTURE.md §3.5.
//
// Always responds 200 to Daraja once the payload is parsed, even if our own
// processing hits an error, so Safaricom doesn't retry-storm us; internal
// failures are logged to raw_callback for the reconciliation job to catch.

import { handlePreflight, corsHeaders } from "../_shared/cors.ts";
import { supabaseAdmin } from "../_shared/supabaseAdmin.ts";

function darajaAck() {
  return new Response(JSON.stringify({ ResultCode: 0, ResultDesc: "Accepted" }), {
    status: 200,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

Deno.serve(async (req) => {
  const preflight = handlePreflight(req);
  if (preflight) return preflight;

  const url = new URL(req.url);
  const expectedSecret = Deno.env.get("DARAJA_CALLBACK_SECRET");
  if (!expectedSecret || url.searchParams.get("token") !== expectedSecret) {
    // Do not leak *why* via an informative error body to an unauthenticated caller.
    return new Response("Not found", { status: 404 });
  }

  let body: any;
  try {
    body = await req.json();
  } catch {
    return darajaAck();
  }

  const stkCallback = body?.Body?.stkCallback;
  const checkoutRequestId: string | undefined = stkCallback?.CheckoutRequestID;
  if (!checkoutRequestId) {
    return darajaAck();
  }

  const admin = supabaseAdmin();

  const { data: txn } = await admin
    .from("transactions")
    .select("id, status")
    .eq("mpesa_checkout_request_id", checkoutRequestId)
    .maybeSingle();

  if (!txn) {
    return darajaAck();
  }

  // Idempotent: a duplicate callback delivery for an already-settled
  // transaction is a no-op, not a double-credit.
  if (txn.status !== "pending") {
    return darajaAck();
  }

  const resultCode: number = stkCallback?.ResultCode ?? 1;

  if (resultCode === 0) {
    const items: Array<{ Name: string; Value: unknown }> =
      stkCallback?.CallbackMetadata?.Item ?? [];
    const receiptItem = items.find((i) => i.Name === "MpesaReceiptNumber");

    await admin
      .from("transactions")
      .update({
        status: "success",
        mpesa_receipt_number: receiptItem?.Value ? String(receiptItem.Value) : null,
        raw_callback: body,
      })
      .eq("id", txn.id);
  } else {
    await admin
      .from("transactions")
      .update({
        status: "failed",
        failure_reason: stkCallback?.ResultDesc ?? "Payment failed",
        raw_callback: body,
      })
      .eq("id", txn.id);
  }

  return darajaAck();
});
