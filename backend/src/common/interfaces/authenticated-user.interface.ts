import type { UserRole } from '@prisma/client';

/** Shape attached to `req.user` by JwtStrategy after a valid access token. */
export interface AuthenticatedUser {
  id: string;
  role: UserRole;
  phoneNumber: string | null;
  email: string | null;
}
