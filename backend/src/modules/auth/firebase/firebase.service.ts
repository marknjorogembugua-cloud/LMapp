import { Injectable, Logger, ServiceUnavailableException } from '@nestjs/common';
import { cert, getApps, initializeApp, type App } from 'firebase-admin/app';
import { getAuth, type DecodedIdToken } from 'firebase-admin/auth';
import { AppConfigService } from '../../../config/app-config.service';

/**
 * Thin wrapper over firebase-admin, used only to verify ID tokens minted
 * client-side by Firebase Auth (phone OTP + Google sign-in both land here).
 * Initialization is lazy so the app still boots in environments (local dev,
 * CI) that don't have Firebase credentials configured yet.
 */
@Injectable()
export class FirebaseService {
  private readonly logger = new Logger(FirebaseService.name);
  private app: App | null = null;

  constructor(private readonly config: AppConfigService) {}

  private getApp(): App {
    if (this.app) return this.app;

    const existing = getApps();
    if (existing.length > 0) {
      this.app = existing[0];
      return this.app;
    }

    const { projectId, clientEmail, privateKey } = this.config.firebase;
    if (!projectId || !clientEmail || !privateKey) {
      throw new ServiceUnavailableException({
        code: 'FIREBASE_NOT_CONFIGURED',
        message: 'Firebase credentials are not configured on this environment',
      });
    }

    this.app = initializeApp({ credential: cert({ projectId, clientEmail, privateKey }) });
    this.logger.log('Firebase Admin initialized');
    return this.app;
  }

  async verifyIdToken(idToken: string): Promise<DecodedIdToken> {
    try {
      return await getAuth(this.getApp()).verifyIdToken(idToken);
    } catch (error) {
      this.logger.warn(`Firebase ID token verification failed: ${(error as Error).message}`);
      throw error;
    }
  }
}
