import { BadRequestException, ConflictException, Injectable, UnauthorizedException } from '@nestjs/common';
import { JwtService } from '@nestjs/jwt';
import * as argon2 from 'argon2';
import { createHash, randomBytes } from 'node:crypto';
import ms, { type StringValue } from 'ms';
import type { User } from '@prisma/client';
import { PrismaService } from '../../database/prisma.service';
import { AppConfigService } from '../../config/app-config.service';
import { FirebaseService } from './firebase/firebase.service';
import type { FirebaseExchangeDto } from './dto/firebase-exchange.dto';
import type { EmailRegisterDto } from './dto/email-register.dto';
import type { EmailLoginDto } from './dto/email-login.dto';
import type { JwtAccessPayload, TokenPair } from './interfaces/jwt-payload.interface';
import type { AuthenticatedUser } from '../../common/interfaces/authenticated-user.interface';

@Injectable()
export class AuthService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly jwt: JwtService,
    private readonly config: AppConfigService,
    private readonly firebase: FirebaseService,
  ) {}

  async exchangeFirebaseToken(dto: FirebaseExchangeDto): Promise<TokenPair> {
    const decoded = await this.firebase.verifyIdToken(dto.idToken);

    let user = await this.prisma.user.findUnique({ where: { firebaseUid: decoded.uid } });

    if (!user) {
      const phoneNumber = decoded.phone_number ?? undefined;
      const email = decoded.email ?? undefined;

      // Link to an existing account created via another path (e.g. email/password) before
      // creating a brand new one, so a user never ends up with duplicate accounts.
      user =
        (phoneNumber ? await this.prisma.user.findUnique({ where: { phoneNumber } }) : null) ??
        (email ? await this.prisma.user.findUnique({ where: { email } }) : null);

      if (user) {
        user = await this.prisma.user.update({ where: { id: user.id }, data: { firebaseUid: decoded.uid } });
      } else {
        if (!dto.role) {
          throw new BadRequestException({
            code: 'ROLE_REQUIRED',
            message: 'role is required when registering a new account',
          });
        }
        user = await this.createUser({
          role: dto.role,
          firebaseUid: decoded.uid,
          phoneNumber,
          email,
          fullName: decoded.name ?? 'LinkMe User',
          avatarUrl: decoded.picture,
        });
      }
    }

    this.assertActive(user);
    return this.issueTokenPair(user);
  }

  async registerWithEmail(dto: EmailRegisterDto): Promise<TokenPair> {
    const existing = await this.prisma.user.findUnique({ where: { email: dto.email } });
    if (existing) {
      throw new ConflictException({ code: 'CONFLICT', message: 'An account with this email already exists' });
    }

    const passwordHash = await argon2.hash(dto.password);
    const user = await this.createUser({
      role: dto.role,
      email: dto.email,
      fullName: dto.fullName,
      passwordHash,
    });

    return this.issueTokenPair(user);
  }

  async loginWithEmail(dto: EmailLoginDto): Promise<TokenPair> {
    const user = await this.prisma.user.findUnique({ where: { email: dto.email } });
    if (!user || !user.passwordHash) {
      throw new UnauthorizedException({ code: 'UNAUTHENTICATED', message: 'Invalid email or password' });
    }

    const valid = await argon2.verify(user.passwordHash, dto.password);
    if (!valid) {
      throw new UnauthorizedException({ code: 'UNAUTHENTICATED', message: 'Invalid email or password' });
    }

    this.assertActive(user);
    return this.issueTokenPair(user);
  }

  async refresh(rawRefreshToken: string): Promise<TokenPair> {
    const tokenHash = this.hashToken(rawRefreshToken);
    const stored = await this.prisma.refreshToken.findFirst({ where: { tokenHash, revoked: false } });

    if (!stored || stored.expiresAt < new Date()) {
      throw new UnauthorizedException({ code: 'UNAUTHENTICATED', message: 'Refresh token is invalid or expired' });
    }

    const user = await this.prisma.user.findUnique({ where: { id: stored.userId } });
    if (!user) {
      throw new UnauthorizedException({ code: 'UNAUTHENTICATED', message: 'Refresh token is invalid or expired' });
    }
    this.assertActive(user);

    // Rotate: revoke the used token before issuing a new pair.
    await this.prisma.refreshToken.update({ where: { id: stored.id }, data: { revoked: true } });

    return this.issueTokenPair(user);
  }

  async logout(userId: string, rawRefreshToken: string): Promise<void> {
    const tokenHash = this.hashToken(rawRefreshToken);
    await this.prisma.refreshToken.updateMany({
      where: { userId, tokenHash, revoked: false },
      data: { revoked: true },
    });
  }

  async me(user: AuthenticatedUser) {
    const fullUser = await this.prisma.user.findUniqueOrThrow({
      where: { id: user.id },
      include: { customerProfile: true, workerProfile: true },
    });

    const { passwordHash: _passwordHash, ...safeUser } = fullUser;

    return {
      ...safeUser,
      profileComplete:
        user.role === 'worker'
          ? Boolean(fullUser.workerProfile && fullUser.workerProfile.verificationStatus !== 'unverified')
          : Boolean(fullUser.customerProfile),
    };
  }

  private async createUser(data: {
    role: 'customer' | 'worker';
    fullName: string;
    email?: string;
    phoneNumber?: string;
    firebaseUid?: string;
    passwordHash?: string;
    avatarUrl?: string;
  }): Promise<User> {
    return this.prisma.user.create({
      data: {
        role: data.role,
        fullName: data.fullName,
        email: data.email,
        phoneNumber: data.phoneNumber,
        firebaseUid: data.firebaseUid,
        passwordHash: data.passwordHash,
        avatarUrl: data.avatarUrl,
        ...(data.role === 'customer' ? { customerProfile: { create: {} } } : { workerProfile: { create: {} } }),
      },
    });
  }

  private async issueTokenPair(user: User): Promise<TokenPair> {
    const payload: JwtAccessPayload = { sub: user.id, role: user.role };
    const { accessSecret, accessTtl, refreshTtl } = this.config.jwt;

    const accessToken = await this.jwt.signAsync(payload, { secret: accessSecret, expiresIn: accessTtl });

    const rawRefreshToken = randomBytes(40).toString('hex');
    await this.prisma.refreshToken.create({
      data: {
        userId: user.id,
        tokenHash: this.hashToken(rawRefreshToken),
        expiresAt: new Date(Date.now() + ms(refreshTtl as StringValue)),
      },
    });

    return {
      accessToken,
      refreshToken: rawRefreshToken,
      expiresIn: Math.floor(ms(accessTtl as StringValue) / 1000),
    };
  }

  private hashToken(raw: string): string {
    return createHash('sha256').update(raw).digest('hex');
  }

  private assertActive(user: User) {
    if (user.status !== 'active') {
      throw new UnauthorizedException({ code: 'UNAUTHENTICATED', message: 'Account is not active' });
    }
  }
}
