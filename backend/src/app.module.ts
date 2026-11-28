import { Module } from '@nestjs/common';
import { ConfigModule } from '@nestjs/config';
import { AppController } from './app.controller';
import { PrismaModule } from './prisma/prisma.module';
import { EntitlementModule } from './entitlement/entitlement.module';
import { DevicesModule } from './devices/devices.module';
import { PaymentsModule } from './payments/payments.module';
import { SubscriptionsModule } from './subscriptions/subscriptions.module';

@Module({
  imports: [
    ConfigModule.forRoot({ isGlobal: true }),
    PrismaModule,
    EntitlementModule,
    DevicesModule,
    PaymentsModule,
    SubscriptionsModule,
  ],
  controllers: [AppController],
})
export class AppModule {}

