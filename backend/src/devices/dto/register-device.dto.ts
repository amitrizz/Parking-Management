import { IsNotEmpty, IsString, MinLength } from 'class-validator';

export class RegisterDeviceDto {
  @IsString()
  @IsNotEmpty()
  @MinLength(8)
  deviceFingerprint: string;
}

