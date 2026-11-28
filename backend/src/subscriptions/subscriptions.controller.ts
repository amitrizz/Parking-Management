import { Body, Controller, Post } from '@nestjs/common';
import { IsNotEmpty, IsString, MinLength } from 'class-validator';
import { DevicesService } from '../devices/devices.service';
import { PaymentsService } from '../payments/payments.service';
import { VerifyPaymentDto } from '../payments/dto/payment.dto';

class RefreshEntitlementDto {
  @IsString()
  @IsNotEmpty()
  @MinLength(8)
  deviceFingerprint: string;
}

@Controller('api/v1/subscriptions')
export class SubscriptionsController {
  constructor(
    private readonly devicesService: DevicesService,
    private readonly paymentsService: PaymentsService,
  ) {}

  @Post('activate')
  async activate(@Body() dto: VerifyPaymentDto) {
    return this.paymentsService.verifyAndActivatePayment(dto);
  }

  @Post('refresh')
  async refresh(@Body() dto: RefreshEntitlementDto) {
    return this.devicesService.getDeviceStatus(dto.deviceFingerprint);
  }
}

