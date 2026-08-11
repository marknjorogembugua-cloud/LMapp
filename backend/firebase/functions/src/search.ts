import { onCall } from "firebase-functions/v2/https";
import * as geohash from "ngeohash";
import { db } from "./shared";

function haversineKm(lat1: number, lng1: number, lat2: number, lng2: number): number {
  const R = 6371;
  const dLat = ((lat2 - lat1) * Math.PI) / 180;
  const dLng = ((lng2 - lng1) * Math.PI) / 180;
  const a = Math.sin(dLat / 2) ** 2 + Math.cos((lat1 * Math.PI) / 180) * Math.cos((lat2 * Math.PI) / 180) * Math.sin(dLng / 2) ** 2;
  return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

// Bounding-box-by-geohash-prefix then exact-distance-filter — the standard
// Firestore geo-query pattern (see ARCHITECTURE.md §3.1). Admits a few false
// positives near the box edges, filtered out by the haversineKm check below.
async function nearbyWorkers(lat: number, lng: number, radiusKm: number) {
  const precision = radiusKm > 20 ? 4 : radiusKm > 5 ? 5 : 6;
  const centerHash = geohash.encode(lat, lng, precision);
  const prefix = centerHash.slice(0, precision);

  const snap = await db.collection("workerProfiles")
    .where("verificationStatus", "==", "approved")
    .where("isPaused", "==", false)
    .orderBy("geohash")
    .startAt(prefix)
    .endAt(prefix + "")
    .get();

  return snap.docs
    .map((d) => ({ id: d.id, ...d.data() }) as any)
    .filter((w) => w.lat != null && w.lng != null)
    .map((w) => ({ ...w, distanceKm: haversineKm(lat, lng, w.lat, w.lng) }))
    .filter((w) => w.distanceKm <= radiusKm);
}

export const searchWorkers = onCall(async (request) => {
  const { lat, lng, radiusKm = 25, categoryId, minPrice, maxPrice, minRating, verifiedOnly, emergencyOnly, sort = "nearest", limit = 20 } = request.data;

  let results = lat != null && lng != null
    ? await nearbyWorkers(lat, lng, radiusKm)
    : (await db.collection("workerProfiles").where("verificationStatus", "==", "approved").where("isPaused", "==", false).get())
        .docs.map((d) => ({ id: d.id, ...d.data() }) as any);

  if (categoryId) results = results.filter((w) => w.primaryCategoryId === categoryId);
  if (minPrice != null) results = results.filter((w) => (w.startingPriceCents ?? 0) >= minPrice);
  if (maxPrice != null) results = results.filter((w) => (w.startingPriceCents ?? 0) <= maxPrice);
  if (minRating != null) results = results.filter((w) => (w.ratingAvg ?? 0) >= minRating);
  if (verifiedOnly) results = results.filter((w) => w.verificationTier >= 1);
  if (emergencyOnly) results = results.filter((w) => w.emergencyService);

  const sorters: Record<string, (a: any, b: any) => number> = {
    nearest: (a, b) => (a.distanceKm ?? 1e9) - (b.distanceKm ?? 1e9),
    rating: (a, b) => (b.ratingAvg ?? 0) - (a.ratingAvg ?? 0),
    price_asc: (a, b) => (a.startingPriceCents ?? 1e9) - (b.startingPriceCents ?? 1e9),
    experience: (a, b) => (b.yearsExperience ?? 0) - (a.yearsExperience ?? 0),
    most_booked: (a, b) => (b.completedJobsCount ?? 0) - (a.completedJobsCount ?? 0),
  };
  results.sort(sorters[sort] ?? sorters.nearest);

  return results.slice(0, limit);
});

export const getHomeFeed = onCall(async (request) => {
  const { lat, lng } = request.data as { lat?: number; lng?: number };

  const [nearby, topRated, categoriesSnap] = await Promise.all([
    lat != null && lng != null ? nearbyWorkers(lat, lng, 25) : Promise.resolve([]),
    db.collection("workerProfiles").where("verificationStatus", "==", "approved").where("ratingAvg", ">=", 4)
      .orderBy("ratingAvg", "desc").limit(10).get(),
    db.collection("categories").where("isActive", "==", true).orderBy("sortOrder").get(),
  ]);

  return {
    nearby: nearby.slice(0, 10),
    topRated: topRated.docs.map((d) => ({ id: d.id, ...d.data() })),
    categories: categoriesSnap.docs.map((d) => ({ id: d.id, ...d.data() })),
  };
});

export const getNearbyWorkerPins = onCall(async (request) => {
  const { lat, lng, radiusKm = 25 } = request.data as { lat: number; lng: number; radiusKm?: number };
  const workers = await nearbyWorkers(lat, lng, radiusKm);
  return workers.map((w) => ({
    userId: w.id, fullName: w.fullName, avatarUrl: w.avatarUrl,
    ratingAvg: w.ratingAvg, lat: w.lat, lng: w.lng, isAvailable: !w.isPaused,
  }));
});
