import { onDocumentCreated } from "firebase-functions/v2/firestore";
import { db, messaging } from "./shared";

export const onNotificationCreate = onDocumentCreated("notifications/{id}", async (event) => {
  const notif = event.data?.data();
  if (!notif) return;

  const [prefsSnap, tokensSnap] = await Promise.all([
    db.doc(`notificationPreferences/${notif.userId}_${notif.type}`).get(),
    db.collection("deviceTokens").where("userId", "==", notif.userId).get(),
  ]);

  const transactional = notif.type?.startsWith("booking.") || notif.type?.startsWith("payment.");
  if (!transactional && prefsSnap.exists && prefsSnap.data()?.enabled === false) return;

  const tokens = tokensSnap.docs.map((d) => d.id);
  if (!tokens.length) return;

  await messaging.sendEachForMulticast({
    tokens,
    notification: { title: notif.title, body: notif.body ?? "" },
    data: notif.data ?? {},
  });
});
