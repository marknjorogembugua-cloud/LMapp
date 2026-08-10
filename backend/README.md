# Emun backend

This is a **Supabase project**, not an application server — see [`../docs/ARCHITECTURE.md`](../docs/ARCHITECTURE.md) §3 for the full rationale (managed Postgres + PostGIS, Row Level Security as the authorization layer, PostgREST for CRUD, Postgres RPC functions for atomic business logic, Edge Functions for anything that needs the outside world).

> **Note:** `src/`, `prisma/`, `docker-compose.yml`, `Dockerfile`, `nest-cli.json`, and the root `package.json` in this folder are the **superseded NestJS scaffold** from the original Flutter/NestJS plan. They're left in place rather than deleted so nothing is lost without your say-so — once you've confirmed the Supabase direction is final, it's safe to remove them (`rm -rf src prisma docker-compose.yml Dockerfile nest-cli.json tsconfig*.json eslint.config.mjs package.json package-lock.json node_modules test`), keeping only `supabase/` and this README.

## Local development

Requires the [Supabase CLI](https://supabase.com/docs/guides/cli) and Docker.

```bash
cd backend
supabase start                 # boots Postgres, Auth, Realtime, Storage, Studio locally
supabase db reset              # applies supabase/migrations/*.sql + supabase/seed.sql
supabase functions serve --env-file supabase/functions/.env
```

Studio (local admin UI for the database) runs at `http://localhost:54323` once `supabase start` completes.

## Project layout

```
backend/supabase/
├── config.toml              # local dev stack config
├── migrations/               # schema, RLS policies, RPC functions — applied in order
├── seed.sql                  # categories + trust badge definitions for local/dev
└── functions/
    ├── _shared/               # CORS headers, service-role/caller Supabase clients, error envelope
    ├── mpesa-stk-push/        # initiates a Daraja STK push
    ├── mpesa-callback/        # public Daraja webhook (shared-secret checked, not a user JWT)
    └── .env.example            # secrets template for local function development
```

See [`../docs/DATABASE_SCHEMA.md`](../docs/DATABASE_SCHEMA.md) for the full schema/RLS design and [`../docs/API_SPEC.md`](../docs/API_SPEC.md) for what's exposed via direct table access vs. RPC vs. Edge Functions.

## Deploying

```bash
supabase link --project-ref <project-ref>
supabase db push                                    # apply migrations
supabase functions deploy mpesa-stk-push
supabase functions deploy mpesa-callback
supabase secrets set --env-file supabase/functions/.env   # per-environment, not the example file
```

Each of `dev`, `staging`, and `production` is a **separate Supabase project** (own database, own secrets, own Daraja credentials — sandbox for dev/staging, production keys gated to `production`), not just a schema split within one project.
