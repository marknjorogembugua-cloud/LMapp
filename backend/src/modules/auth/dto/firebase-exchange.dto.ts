import { ApiPropertyOptional, ApiProperty } from '@nestjs/swagger';
import { IsIn, IsNotEmpty, IsOptional, IsString } from 'class-validator';

export class FirebaseExchangeDto {
  @ApiProperty({ description: 'Firebase ID token obtained client-side (phone OTP or Google sign-in)' })
  @IsString()
  @IsNotEmpty()
  idToken!: string;

  @ApiPropertyOptional({
    description: 'Required only the first time a new account is created via this identity',
    enum: ['customer', 'worker'],
  })
  @IsOptional()
  @IsIn(['customer', 'worker'])
  role?: 'customer' | 'worker';
}
