-- Emun — extensions and enums
-- See docs/DATABASE_SCHEMA.md for the full design rationale.

create extension if not exists "pgcrypto";
create extension if not exists "postgis";

create type user_role as enum ('customer', 'worker', 'admin');
create type account_status as enum ('active', 'suspended', 'deleted');
create type verification_status as enum ('unverified', 'pending', 'approved', 'rejected');
create type media_type as enum ('image', 'video');
create type booking_status as enum (
  'requested', 'countered', 'confirmed', 'in_progress',
  'completed', 'reviewed', 'declined', 'cancelled', 'disputed'
);
create type payment_method as enum ('cash', 'mpesa');
create type payment_type as enum ('deposit', 'balance', 'full', 'refund');
create type transaction_status as enum ('pending', 'success', 'failed', 'refunded');
create type review_direction as enum ('customer_to_worker', 'worker_to_customer');
create type review_status as enum ('visible', 'hidden');
create type message_type as enum ('text', 'image', 'voice', 'location', 'quick_reply');
create type message_status as enum ('sent', 'delivered', 'read');
create type dispute_status as enum ('open', 'under_review', 'resolved');
create type notification_channel_status as enum ('unread', 'read');
