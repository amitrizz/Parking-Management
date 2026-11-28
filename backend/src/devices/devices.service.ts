import { Injectable, NotFoundException } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { DeviceStatus, SubscriptionStatus } from '@prisma/client';
import { PrismaService } from '../prisma/prisma.service';
import {
  EntitlementPlan,
  EntitlementService,
  EntitlementStatus,
  SignedEntitlement,
} from '../entitlement/entitlement.service';

export interface DeviceEntitlementResponse {
  deviceId: string;
  deviceStatus: DeviceStatus;
  trialStartAt: string;
  trialEndAt: string;
  activeSubscriptionEndAt: string | null;
  entitlement: SignedEntitlement;
}

@Injectable()
export class DevicesService {
  private readonly trialDays: number;

  constructor(
    private readonly prisma: PrismaService,
    private readonly entitlementService: EntitlementService,
    private readonly configService: ConfigService,
  ) {
    this.trialDays = Number(this.configService.get<string>('TRIAL_DAYS') ?? '7');
  }

  /**
   * Registers a device idempotently.
   * Reinstalling the app with the same deviceFingerprint will NEVER reset the 7-day trial.
   */
  async registerDevice(rawFingerprint: string): Promise<DeviceEntitlementResponse> {
    const fingerprintHash = this.entitlementService.hashDeviceFingerprint(rawFingerprint);
    const now = new Date();

    let device = await this.prisma.registeredDevice.findUnique({
      where: { deviceFingerprint: fingerprintHash },
      include: {
        subscriptions: {
          where: { status: SubscriptionStatus.ACTIVE },
          orderBy: { endAt: 'desc' },
          take: 1,
        },
      },
    });

    if (!device) {
      const trialEnd = new Date(now.getTime() + this.trialDays * 24 * 60 * 60 * 1000);
      device = await this.prisma.registeredDevice.create({
        data: {
          deviceFingerprint: fingerprintHash,
          firstRegisteredAt: now,
          trialStartAt: now,
          trialEndAt: trialEnd,
          deviceStatus: DeviceStatus.TRIAL,
          lastVerifiedAt: now,
        },
        include: {
          subscriptions: true,
        },
      });
    } else {
      await this.prisma.registeredDevice.update({
        where: { id: device.id },
        data: { lastVerifiedAt: now },
      });
    }

    return this.buildEntitlementResponse(rawFingerprint, device, now);
  }

  async getDeviceStatus(rawFingerprint: string): Promise<DeviceEntitlementResponse> {
    const fingerprintHash = this.entitlementService.hashDeviceFingerprint(rawFingerprint);
    const now = new Date();

    const device = await this.prisma.registeredDevice.findUnique({
      where: { deviceFingerprint: fingerprintHash },
      include: {
        subscriptions: {
          where: { status: SubscriptionStatus.ACTIVE },
          orderBy: { endAt: 'desc' },
          take: 1,
        },
      },
    });

    if (!device) {
      throw new NotFoundException('Device is not registered');
    }

    await this.prisma.registeredDevice.update({
      where: { id: device.id },
      data: { lastVerifiedAt: now },
    });

    return this.buildEntitlementResponse(rawFingerprint, device, now);
  }

  async buildEntitlementResponse(
    rawFingerprint: string,
    device: {
      id: string;
      deviceStatus: DeviceStatus;
      trialStartAt: Date;
      trialEndAt: Date;
      subscriptions: Array<{ endAt: Date; status: SubscriptionStatus }>;
    },
    now: Date = new Date(),
  ): Promise<DeviceEntitlementResponse> {
    const activeSub = device.subscriptions.find(
      (s) => s.status === SubscriptionStatus.ACTIVE && s.endAt > now,
    );

    let plan: EntitlementPlan = 'NONE';
    let status: EntitlementStatus = 'EXPIRED';
    let expiresAt: Date = device.trialEndAt;
    let resolvedDeviceStatus: DeviceStatus = device.deviceStatus;

    if (device.deviceStatus === DeviceStatus.BLOCKED) {
      status = 'BLOCKED';
    } else if (activeSub) {
      plan = 'MONTHLY_30D';
      status = 'ACTIVE';
      expiresAt = activeSub.endAt;
      resolvedDeviceStatus = DeviceStatus.ACTIVE;
    } else if (device.trialEndAt > now) {
      plan = 'TRIAL_7D';
      status = 'ACTIVE';
      expiresAt = device.trialEndAt;
      resolvedDeviceStatus = DeviceStatus.TRIAL;
    } else {
      plan = 'NONE';
      status = 'EXPIRED';
      expiresAt = device.trialEndAt;
      resolvedDeviceStatus = DeviceStatus.EXPIRED;
    }

    if (resolvedDeviceStatus !== device.deviceStatus) {
      await this.prisma.registeredDevice.update({
        where: { id: device.id },
        data: { deviceStatus: resolvedDeviceStatus },
      });
    }

    const entitlement = this.entitlementService.signEntitlement({
      deviceFingerprint: rawFingerprint,
      plan,
      status,
      expiresAt,
    });

    return {
      deviceId: device.id,
      deviceStatus: resolvedDeviceStatus,
      trialStartAt: device.trialStartAt.toISOString(),
      trialEndAt: device.trialEndAt.toISOString(),
      activeSubscriptionEndAt: activeSub ? activeSub.endAt.toISOString() : null,
      entitlement,
    };
  }
}

