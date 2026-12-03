import { initializeApp, getApps, cert } from 'firebase-admin/app';
import { getFirestore } from 'firebase-admin/firestore';

export function adminApp() {
  if (getApps().length > 0) return getApps()[0];
  if (process.env.FIREBASE_SERVICE_ACCOUNT) {
    const sa = JSON.parse(Buffer.from(process.env.FIREBASE_SERVICE_ACCOUNT, 'base64').toString());
    return initializeApp({ credential: cert(sa) });
  }
  return initializeApp(); // Application Default Credentials (Firebase Hosting / Cloud Functions)
}

export function adminDb() {
  return getFirestore(adminApp());
}
