import { IsNotEmpty, IsObject, IsOptional, IsString, MinLength } from 'class-validator';

export class PreviousEntitlementDto {
  @IsString()
  @IsNotEmpty()
  payloadBase64: string;

  @IsString()
  @IsNotEmpty()
  signatureBase64: string;
}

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

  @IsObject()
  @IsOptional()
  previousEntitlement?: PreviousEntitlementDto;
}
