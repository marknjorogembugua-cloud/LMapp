import { Injectable } from '@nestjs/common';
import { PrismaService } from '../../database/prisma.service';
import type { UpdateMeDto } from './dto/update-me.dto';

@Injectable()
export class UsersService {
  constructor(private readonly prisma: PrismaService) {}

  async updateMe(userId: string, dto: UpdateMeDto) {
    const { passwordHash: _passwordHash, ...user } = await this.prisma.user.update({
      where: { id: userId },
      data: dto,
    });
    return user;
  }
}
