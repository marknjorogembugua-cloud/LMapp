import { Injectable } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import type { EnvConfig } from './env.validation';

/**
 * Typed facade over ConfigService so the rest of the app never touches
 * raw env var names directly.
 */
@Injectable()
export class AppConfigService {
  constructor(private readonly config: ConfigService<EnvConfig, true>) {}

  get nodeEnv() {
    return this.config.get('NODE_ENV', { infer: true });
  }

  get isProduction() {
    return this.nodeEnv === 'production';
  }

  get port() {
    return this.config.get('PORT', { infer: true });
  }

  get apiPrefix() {
    return this.config.get('API_PREFIX', { infer: true });
  }

  get databaseUrl() {
    return this.config.get('DATABASE_URL', { infer: true });
  }

  get redis() {
    return {
      host: this.config.get('REDIS_HOST', { infer: true }),
      port: this.config.get('REDIS_PORT', { infer: true }),
    };
  }

  get jwt() {
    return {
      accessSecret: this.config.get('JWT_ACCESS_SECRET', { infer: true }),
      accessTtl: this.config.get('JWT_ACCESS_TTL', { infer: true }),
      refreshSecret: this.config.get('JWT_REFRESH_SECRET', { infer: true }),
      refreshTtl: this.config.get('JWT_REFRESH_TTL', { infer: true }),
    };
  }

  get firebase() {
    return {
      projectId: this.config.get('FIREBASE_PROJECT_ID', { infer: true }),
      clientEmail: this.config.get('FIREBASE_CLIENT_EMAIL', { infer: true }),
      privateKey: this.config.get('FIREBASE_PRIVATE_KEY', { infer: true })?.replace(/\\n/g, '\n'),
    };
  }

  get daraja() {
    return {
      env: this.config.get('DARAJA_ENV', { infer: true }),
      consumerKey: this.config.get('DARAJA_CONSUMER_KEY', { infer: true }),
      consumerSecret: this.config.get('DARAJA_CONSUMER_SECRET', { infer: true }),
      shortcode: this.config.get('DARAJA_SHORTCODE', { infer: true }),
      passkey: this.config.get('DARAJA_PASSKEY', { infer: true }),
      callbackUrl: this.config.get('DARAJA_CALLBACK_URL', { infer: true }),
    };
  }

  get r2() {
    return {
      accountId: this.config.get('R2_ACCOUNT_ID', { infer: true }),
      accessKeyId: this.config.get('R2_ACCESS_KEY_ID', { infer: true }),
      secretAccessKey: this.config.get('R2_SECRET_ACCESS_KEY', { infer: true }),
      publicBucket: this.config.get('R2_BUCKET_PUBLIC', { infer: true }),
      privateBucket: this.config.get('R2_BUCKET_PRIVATE', { infer: true }),
    };
  }

  get googleMapsServerKey() {
    return this.config.get('GOOGLE_MAPS_SERVER_KEY', { infer: true });
  }
}
