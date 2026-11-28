import {
  BadRequestException,
  Injectable,
  NotFoundException,
  UnauthorizedException,
} from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import {
  DeviceStatus,
  PlanType,
  SubscriptionStatus,
  TransactionStatus,
} from '../prisma/licensing.types';
import { createHmac, randomUUID } from 'crypto';
import { PrismaService } from '../prisma/prisma.service';
import { EntitlementService } from '../entitlement/entitlement.service';
import { DevicesService, DeviceEntitlementResponse } from '../devices/devices.service';

@Injectable()
export class PaymentsService {
  private readonly appId: string;
  private readonly secretKey: string;
  private readonly cfEnv: 'sandbox' | 'production';
  private readonly apiVersion: string;
  private readonly webhookSecret: string;
  private readonly stubMode: boolean;
  private readonly subscriptionPricePaise: number;
  private readonly subscriptionDays: number;

  constructor(
    private readonly prisma: PrismaService,
    private readonly configService: ConfigService,
    private readonly entitlementService: EntitlementService,
    private readonly devicesService: DevicesService,
  ) {
    this.appId = this.configService.get<string>('CASHFREE_APP_ID') ?? '';
    this.secretKey = this.configService.get<string>('CASHFREE_SECRET_KEY') ?? '';
    this.cfEnv =
      this.configService.get<string>('CASHFREE_ENV') === 'production'
        ? 'production'
        : 'sandbox';
    this.apiVersion =
      this.configService.get<string>('CASHFREE_API_VERSION') ?? '2023-08-01';
    this.webhookSecret =
      this.configService.get<string>('CASHFREE_WEBHOOK_SECRET') ?? this.secretKey;
    this.stubMode =
      !this.appId || !this.secretKey || this.appId === 'cf_test_stub';
    this.subscriptionPricePaise = Number(
      this.configService.get<string>('SUBSCRIPTION_PRICE_PAISE') ?? '9900',
    );
    this.subscriptionDays = Number(
      this.configService.get<string>('SUBSCRIPTION_DAYS') ?? '30',
    );
  }

  private get cfBaseUrl(): string {
    return this.cfEnv === 'production'
      ? 'https://api.cashfree.com/pg'
      : 'https://sandbox.cashfree.com/pg';
  }

  async createOrder(
    rawFingerprint: string,
    customerPhone = '9876543210',
    customerEmail = 'owner@parkingmanager.local',
  ) {
    const fingerprintHash =
      this.entitlementService.hashDeviceFingerprint(rawFingerprint);
    let device = await this.prisma.registeredDevice.findUnique({
      where: { deviceFingerprint: fingerprintHash },
    });

    if (!device) {
      await this.devicesService.registerDevice(rawFingerprint);
      device = await this.prisma.registeredDevice.findUnique({
        where: { deviceFingerprint: fingerprintHash },
      });
    }

    if (!device) {
      throw new NotFoundException('Unable to register device for payment order');
    }
    if (device.deviceStatus === DeviceStatus.BLOCKED) {
      throw new UnauthorizedException('Device is blocked');
    }

    const orderId = `pm_sub_${device.id.slice(0, 8)}_${Date.now()}`;
    const amountInr = Number((this.subscriptionPricePaise / 100).toFixed(2));
    let paymentSessionId: string;
    let resolvedOrderId = orderId;

    if (this.stubMode) {
      paymentSessionId = `session_stub_${randomUUID().replace(/-/g, '').slice(0, 14)}`;
    } else {
      const response = await fetch(`${this.cfBaseUrl}/orders`, {
        method: 'POST',
        headers: {
          'x-client-id': this.appId,
          'x-client-secret': this.secretKey,
          'x-api-version': this.apiVersion,
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          order_id: orderId,
          order_amount: amountInr,
          order_currency: 'INR',
          customer_details: {
            customer_id: device.id,
            customer_name: 'Parking Owner',
            customer_email: customerEmail,
            customer_phone: customerPhone,
          },
          order_note: 'Parking Manager 30-Day Subscription',
        }),
      });

      const cfData = (await response.json()) as {
        order_id?: string;
        payment_session_id?: string;
        message?: string;
      };
      if (!response.ok || !cfData.payment_session_id) {
        throw new BadRequestException(
          cfData.message || 'Cashfree order creation failed',
        );
      }
      resolvedOrderId = cfData.order_id ?? orderId;
      paymentSessionId = cfData.payment_session_id;
    }

    const tx = await this.prisma.subscriptionTransaction.create({
      data: {
        deviceId: device.id,
        gatewayOrderId: resolvedOrderId,
        amount: this.subscriptionPricePaise,
        status: TransactionStatus.CREATED,
      },
    });

    return {
      provider: 'CASHFREE',
      transactionId: tx.id,
      orderId: resolvedOrderId,
      paymentSessionId,
      amount: this.subscriptionPricePaise,
      amountInr,
      currency: 'INR',
      environment: this.cfEnv,
      stubMode: this.stubMode,
    };
  }

  async verifyAndActivatePayment(params: {
    deviceFingerprint: string;
    orderId: string;
    paymentId?: string;
    previousEntitlement?: { payloadBase64: string; signatureBase64: string };
  }): Promise<DeviceEntitlementResponse> {
    let verifiedPaymentId = params.paymentId ?? `cf_pay_${Date.now()}`;

    if (!this.stubMode) {
      const response = await fetch(`${this.cfBaseUrl}/orders/${params.orderId}`, {
        headers: {
          'x-client-id': this.appId,
          'x-client-secret': this.secretKey,
          'x-api-version': this.apiVersion,
        },
      });
      const cfOrder = (await response.json()) as {
        order_status?: string;
        cf_order_id?: string;
      };
      if (!response.ok || cfOrder.order_status !== 'PAID') {
        throw new BadRequestException(
          `Cashfree payment is not completed (status: ${cfOrder.order_status ?? 'UNKNOWN'})`,
        );
      }
      if (cfOrder.cf_order_id) {
        verifiedPaymentId = String(cfOrder.cf_order_id);
      }
    }

    let verifiedPrevEnd: Date | undefined;
    if (params.previousEntitlement) {
      const ok = this.entitlementService.verifyEntitlement(
        params.previousEntitlement.payloadBase64,
        params.previousEntitlement.signatureBase64,
      );
      if (ok) {
        try {
          const decoded = JSON.parse(
            Buffer.from(
              params.previousEntitlement.payloadBase64,
              'base64',
            ).toString('utf8'),
          ) as { plan?: string; status?: string; expiresAt?: string };
          if (
            decoded.plan === 'MONTHLY_30D' &&
            decoded.status === 'ACTIVE' &&
            decoded.expiresAt
          ) {
            const parsed = new Date(decoded.expiresAt);
            if (!Number.isNaN(parsed.getTime()) && parsed > new Date()) {
              verifiedPrevEnd = parsed;
            }
          }
        } catch {
          // ignore malformed payload
        }
      }
    }

    await this.activateByOrderId(
      params.orderId,
      verifiedPaymentId,
      params.deviceFingerprint,
      verifiedPrevEnd,
    );
    return this.devicesService.getDeviceStatus(params.deviceFingerprint);
  }

  /**
   * Verifies Cashfree Webhook signature:
   * Base64(HMAC-SHA256(timestamp + rawBody, webhookSecret))
   */
  async handleWebhook(
    rawBody: string,
    signatureHeader: string | undefined,
    timestampHeader: string | undefined,
  ) {
    if (!signatureHeader || !timestampHeader) {
      throw new UnauthorizedException('Missing Cashfree webhook signature headers');
    }
    const expected = createHmac('sha256', this.webhookSecret)
      .update(`${timestampHeader}${rawBody}`)
      .digest('base64');
    if (expected !== signatureHeader) {
      throw new UnauthorizedException('Invalid Cashfree webhook signature');
    }

    const event = JSON.parse(rawBody) as {
      type?: string;
      data?: {
        order?: { order_id?: string };
        payment?: { cf_payment_id?: string | number; payment_status?: string };
      };
    };

    if (
      event.type === 'PAYMENT_SUCCESS_WEBHOOK' &&
      event.data?.order?.order_id &&
      event.data?.payment?.payment_status === 'SUCCESS'
    ) {
      await this.activateByOrderId(
        event.data.order.order_id,
        String(event.data.payment.cf_payment_id ?? 'cf_webhook'),
      );
    }
    return { received: true };
  }

  async activateByOrderId(
    orderId: string,
    paymentId: string,
    rawFingerprint?: string,
    verifiedPrevEnd?: Date,
  ): Promise<void> {
    const now = new Date();
    if (rawFingerprint) {
      await this.devicesService.registerDevice(rawFingerprint);
    }
    await this.prisma.$transaction(async (tx) => {
      let transaction = await tx.subscriptionTransaction.findUnique({
        where: { gatewayOrderId: orderId },
      });
      if (!transaction && rawFingerprint) {
        const fpHash = this.entitlementService.hashDeviceFingerprint(rawFingerprint);
        const dev = await tx.registeredDevice.findUnique({
          where: { deviceFingerprint: fpHash },
        });
        if (dev) {
          transaction = await tx.subscriptionTransaction.create({
            data: {
              deviceId: dev.id,
              gatewayOrderId: orderId,
              amount: this.subscriptionPricePaise,
              status: TransactionStatus.CREATED,
            },
          });
        }
      }
      if (!transaction) {
        throw new NotFoundException(`Order ${orderId} not found`);
      }
      if (transaction.status === TransactionStatus.VERIFIED) {
        return;
      }

      const existingActive = await tx.appSubscription.findFirst({
        where: {
          deviceId: transaction.deviceId,
          status: SubscriptionStatus.ACTIVE,
          endAt: { gt: now },
        },
        orderBy: { endAt: 'desc' },
      });

      let baseStart = existingActive ? existingActive.endAt : now;
      if (verifiedPrevEnd && verifiedPrevEnd > baseStart) {
        baseStart = verifiedPrevEnd;
      }
      const newEnd = new Date(
        baseStart.getTime() + this.subscriptionDays * 24 * 60 * 60 * 1000,
      );

      if (existingActive) {
        await tx.appSubscription.update({
          where: { id: existingActive.id },
          data: { status: SubscriptionStatus.EXPIRED },
        });
      }

      const subscription = await tx.appSubscription.create({
        data: {
          deviceId: transaction.deviceId,
          planType: PlanType.MONTHLY_30D,
          startAt: now,
          endAt: newEnd,
          status: SubscriptionStatus.ACTIVE,
        },
      });

      await tx.subscriptionTransaction.update({
        where: { id: transaction.id },
        data: {
          subscriptionId: subscription.id,
          gatewayPaymentId: paymentId,
          status: TransactionStatus.VERIFIED,
          verifiedAt: now,
        },
      });

      await tx.registeredDevice.update({
        where: { id: transaction.deviceId },
        data: {
          deviceStatus: DeviceStatus.ACTIVE,
          lastVerifiedAt: now,
        },
      });
    });
  }
}
