import { createClient, type SupabaseClient } from "https://esm.sh/@supabase/supabase-js@2";

// Service-role client: bypasses RLS entirely. Only ever constructed inside
// an Edge Function using the server-side SUPABASE_SERVICE_ROLE_KEY secret —
// never shipped to the Android app or the admin dashboard's browser bundle.
// See docs/ARCHITECTURE.md §4.
export function supabaseAdmin(): SupabaseClient {
  const url = Deno.env.get("SUPABASE_URL");
  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  if (!url || !serviceRoleKey) {
    throw new Error("SUPABASE_URL / SUPABASE_SERVICE_ROLE_KEY not configured");
  }
  return createClient(url, serviceRoleKey, {
    auth: { autoRefreshToken: false, persistSession: false },
  });
}

// Client scoped to the caller's own JWT: respects RLS as that user. Used
// where a function needs to know "who is calling" (e.g. to re-check their
// role) without granting it blanket service-role access.
export function supabaseAsCaller(req: Request): SupabaseClient {
  const url = Deno.env.get("SUPABASE_URL");
  const anonKey = Deno.env.get("SUPABASE_ANON_KEY");
  if (!url || !anonKey) {
    throw new Error("SUPABASE_URL / SUPABASE_ANON_KEY not configured");
  }
  const authHeader = req.headers.get("Authorization") ?? "";
  return createClient(url, anonKey, {
    global: { headers: { Authorization: authHeader } },
    auth: { autoRefreshToken: false, persistSession: false },
  });
}
