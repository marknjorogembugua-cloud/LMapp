import { corsHeaders } from "./cors.ts";

// Matches the Edge Function error envelope documented in docs/API_SPEC.md §6.
export type ErrorCode =
  | "UNAUTHENTICATED"
  | "FORBIDDEN"
  | "VALIDATION_ERROR"
  | "CONFLICT"
  | "RATE_LIMITED"
  | "PAYMENT_PROVIDER_ERROR"
  | "INTERNAL";

const STATUS_BY_CODE: Record<ErrorCode, number> = {
  UNAUTHENTICATED: 401,
  FORBIDDEN: 403,
  VALIDATION_ERROR: 400,
  CONFLICT: 409,
  RATE_LIMITED: 429,
  PAYMENT_PROVIDER_ERROR: 502,
  INTERNAL: 500,
};

export class FunctionError extends Error {
  code: ErrorCode;
  details?: unknown;

  constructor(code: ErrorCode, message: string, details?: unknown) {
    super(message);
    this.code = code;
    this.details = details;
  }
}

export function errorResponse(err: unknown): Response {
  const fnError =
    err instanceof FunctionError
      ? err
      : new FunctionError("INTERNAL", err instanceof Error ? err.message : "Unhandled error");

  return new Response(
    JSON.stringify({
      error: {
        code: fnError.code,
        message: fnError.message,
        details: fnError.details ?? {},
      },
    }),
    {
      status: STATUS_BY_CODE[fnError.code],
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    },
  );
}

export function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}
