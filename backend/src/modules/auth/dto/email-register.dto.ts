import { ApiProperty } from '@nestjs/swagger';
import { IsEmail, IsIn, IsString, Length } from 'class-validator';

export class EmailRegisterDto {
  @ApiProperty()
  @IsEmail()
  email!: string;

  @ApiProperty({ minLength: 8 })
  @IsString()
  @Length(8, 72, { message: 'Password must be between 8 and 72 characters' })
  password!: string;

  @ApiProperty()
  @IsString()
  @Length(2, 120)
  fullName!: string;

  @ApiProperty({ enum: ['customer', 'worker'] })
  @IsIn(['customer', 'worker'])
  role!: 'customer' | 'worker';
}
