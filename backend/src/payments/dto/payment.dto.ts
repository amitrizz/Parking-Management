import { IsNotEmpty, IsOptional, IsString, MinLength } from 'class-validator';

export class CreateOrderDto {
  @IsString()
  @IsNotEmpty()
  @MinLength(8)
  deviceFingerprint: string;

  @IsString()
  @IsOptional()
  customerPhone?: string;

  @IsString()
  @IsOptional()
  customerEmail?: string;
}

export class VerifyPaymentDto {
  @IsString()
  @IsNotEmpty()
  @MinLength(8)
  deviceFingerprint: string;

  @IsString()
  @IsNotEmpty()
  orderId: string;

  @IsString()
  @IsOptional()
  paymentId?: string;
}
