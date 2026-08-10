import type { UserRole } from '@prisma/client';

export interface JwtAccessPayload {
  sub: string;
  role: UserRole;
}

export interface TokenPair {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
}
