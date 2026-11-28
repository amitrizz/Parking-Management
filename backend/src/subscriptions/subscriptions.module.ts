import { Module } from '@nestjs/common';
import { DevicesModule } from '../devices/devices.module';
import { PaymentsModule } from '../payments/payments.module';
import { SubscriptionsController } from './subscriptions.controller';

@Module({
  imports: [DevicesModule, PaymentsModule],
  controllers: [SubscriptionsController],
})
export class SubscriptionsModule {}

