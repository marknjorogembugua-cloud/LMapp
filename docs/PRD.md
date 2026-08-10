# Emun — Product Requirements Document (PRD)

**"Kenya's Trusted Marketplace for Skilled Workers"**

*Emun (אמון) is Hebrew for "trust" — the brand name is a direct statement of the product's core value proposition (§6, principle 6).*

Status: Draft v1 · Owner: TBD · Last updated: 2026-08-10

---

## 1. Vision

Make hiring a local skilled worker in Kenya as easy, fast, and trustworthy as ordering a ride on Uber — optimized for Android, low-end devices, patchy connectivity, and M-Pesa as the default payment rail.

## 2. Problem

Customers currently find workers (electricians, plumbers, fundis, etc.) through word of mouth or informal WhatsApp/Facebook groups. There is no reliable way to:
- Verify a worker's identity or track record before letting them into your home
- Compare price, availability, and quality across nearby workers
- Pay safely with a paper trail (most cash transactions have no receipt or recourse)
- Hold either party accountable when a job goes wrong

Workers, in turn, have no reliable channel to generate consistent demand or build a portable reputation.

## 3. Target Market

- **Primary geography:** Kenya, starting with Nairobi and 1–2 secondary metros (e.g., Mombasa, Kisumu) for launch, expanding county-by-county.
- **Device profile:** Android-first (assume 90%+ Android), mid/low-end devices (2–4GB RAM), inconsistent 3G/4G connectivity, data-cost-sensitive users.
- **Payment profile:** M-Pesa is the default and often only payment method users trust.
- **Behavioral profile:** High trust in referrals and ratings, strong existing habit of WhatsApp for business communication, meaningful share of users more comfortable with voice than typed text.

## 4. Personas

| Persona | Description | Key need |
|---|---|---|
| **Grace, 34, Customer** | Nairobi apartment renter, smartphone owner, moderate data budget | Find a verified electrician *today*, pay safely, avoid scams |
| **Kevin, 27, Worker (Fundi)** | Electrician, Android phone, limited typing comfort | Steady stream of jobs, fast M-Pesa payouts, build a reputation that isn't tied to one customer relationship |
| **Wanjiru, Admin/Ops** | Emun operations staff | Vet worker identities quickly, resolve disputes fairly, keep the marketplace safe |

## 5. User Types & Core Permissions

### Customer
Register/login, search & filter workers, view profiles, book workers, chat/call, pay (cash or M-Pesa deposit), rate & review, save favorites, track booking status, request emergency services.

### Worker
Register, complete identity verification (ID + selfie + phone), build profile (skills, portfolio, certificates, pricing, availability), receive/accept/decline/counter-offer bookings, navigate to customer, receive payments, rate customers, build reputation via badges.

### Admin
Approve/reject worker verification, moderate reviews, resolve disputes, manage service categories, manage featured workers, suspend/reinstate accounts, view analytics and revenue, view payment/transaction records.

## 6. Product Principles (non-negotiable design constraints)

1. **Fast on bad networks** — every core screen must be usable on 3G with aggressive caching; assume requests can fail or time out.
2. **Offline-friendly** — browsing recently viewed workers, draft bookings, and chat message composition must survive connectivity loss and sync when back online.
3. **Mobile-first, one-handed** — bottom navigation, large tap targets, minimal nested navigation.
4. **Visual over textual** — category icons, photos, star ratings, and badges carry more weight than paragraphs of text.
5. **Low literacy / first-smartphone friendly** — voice notes as a first-class input in chat and job descriptions; minimal required typing during onboarding.
6. **Trust is the product** — verification badges, review authenticity, and dispute resolution are treated as core features, not afterthoughts.

## 7. Service Categories (v1)

Electrical, Plumbing, Cleaning, Painting, Construction, Mechanics, Moving, Furniture Assembly, Appliance Repair, Beauty, Photography, Events, Tutoring, Gardening, Delivery, Car Wash, Tailoring, Computer Repair, Phone Repair, Graphic Design, Writing, Virtual Assistance.

Categories are admin-managed and dynamically extensible (new categories require no app release).

## 8. Feature Scope by Phase

### Phase 1 — MVP (launch)
- Phone OTP auth (primary), Google login, email login
- Worker onboarding + verification (ID, selfie, phone) — manual admin approval
- Worker profile (photo, bio, skills, county/town, GPS, price, availability, portfolio images)
- Customer home: search bar, nearby workers, popular categories, top-rated
- Search & filters: category, location, price, rating, distance, verified, open now
- List view + basic map view of nearby workers
- Booking flow: date/time, job description, photos, address, budget → accept/decline
- In-app chat: text, images, location sharing
- Click-to-call and WhatsApp deep link
- Payments: cash (mark-as-paid) + M-Pesa STK Push deposit
- Ratings & reviews (customer → worker), star average on profile
- Push notifications: booking lifecycle events
- Admin dashboard: worker approval, category management, dispute inbox (basic), user management

### Phase 2 — Growth
- Voice notes in chat, negotiation/counter-offer flow, milestone payments, refund workflow
- Trust badges (Verified ID, Top Rated, 100 Jobs, Fast Response, Repeat Clients)
- Worker → customer ratings, "would hire again"
- AI recommendations on home feed, trending/seasonal services, special offers
- Live navigation + ETA on map view
- Recently viewed, favorites, advanced sort (most booked, most experienced)
- Business license upload for worker verification tier 2
- Analytics & revenue dashboards for admin

### Phase 3 — Scale
- In-app wallet, video consultation, background verification checks
- Multi-county expansion tooling, featured worker placements/monetization
- Fraud detection automation, advanced audit logging

## 9. Out of Scope (v1)

- iOS app (native Android is the only client at launch; an iOS app, if ever built, is a separate future project — no cross-platform framework is shared)
- In-app wallet / stored-value payments
- Automated background checks
- Video calling
- Multi-language i18n beyond English/Swahili strings scaffolding (structure for it, don't fully localize yet)

## 10. Success Metrics

- **Activation:** % of workers completing verification within 48h of signup
- **Liquidity:** median time from booking request to worker acceptance
- **Trust:** % of bookings with a completed review; average rating distribution
- **Payments:** % of bookings paid via M-Pesa vs cash; STK Push success rate
- **Retention:** customer D30 repeat booking rate; worker week-4 retention
- **Reliability:** crash-free session rate, p95 API latency on 3G

## 11. Key Risks

| Risk | Mitigation |
|---|---|
| Fake/unverifiable worker identities | Manual admin review at launch; ID + selfie match; phased trust badges |
| M-Pesa integration failures (STK timeout, callback delays) | Idempotent payment state machine, reconciliation job, manual fallback to cash |
| Low-end device performance | Native Android (Kotlin/Jetpack Compose) with lean composables, image compression, pagination, Room-backed offline cache (Phase 1 architecture decision) |
| Dispute abuse (fraud on either side) | Evidence upload (photos/chat log) attached to disputes, admin arbitration workflow, audit logs |
| Cold-start liquidity (no workers = no customers, vice versa) | Launch single-metro, single-category-first seeding strategy (ops-led worker recruitment) |

## 12. Open Questions for Stakeholder Sign-off

1. Launch metro(s) and category priority order?
2. Deposit percentage/amount policy for bookings — fixed, worker-set, or platform default?
3. Commission model — do we take a cut of bookings, subscription for workers, or featured-listing fees?
4. Dispute SLA — target resolution time?
