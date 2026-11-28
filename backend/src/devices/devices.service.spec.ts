import { ConfigService } from '@nestjs/config';
import { DeviceStatus } from '../prisma/licensing.types';
import { DevicesService } from './devices.service';
import { EntitlementService } from '../entitlement/entitlement.service';
import { PrismaService } from '../prisma/prisma.service';

describe('DevicesService', () => {
  it('does not reset trial when an already-registered device registers again (reinstall protection)', async () => {
    const firstReg = new Date('2026-11-01T00:00:00Z');
    const trialEnd = new Date('2026-11-08T00:00:00Z');
    const existingDevice = {
      id: 'dev-1',
      deviceFingerprint: 'hash',
      firstRegisteredAt: firstReg,
      trialStartAt: firstReg,
      trialEndAt: trialEnd,
      deviceStatus: DeviceStatus.TRIAL,
      lastVerifiedAt: firstReg,
      createdAt: firstReg,
      subscriptions: [],
    };

    const prismaMock = {
      registeredDevice: {
        findUnique: jest.fn().mockResolvedValue(existingDevice),
        update: jest.fn().mockResolvedValue(existingDevice),
        create: jest.fn(),
      },
    } as unknown as PrismaService;

    const configMock = {
      get: (key: string) => (key === 'TRIAL_DAYS' ? '7' : undefined),
    } as unknown as ConfigService;
    const entitlementService = new EntitlementService(configMock);
    const service = new DevicesService(prismaMock, entitlementService, configMock);

    const response = await service.registerDevice('raw-device-fingerprint-123');

    expect(prismaMock.registeredDevice.create).not.toHaveBeenCalled();
    expect(response.trialStartAt).toBe(firstReg.toISOString());
    expect(response.trialEndAt).toBe(trialEnd.toISOString());
    expect(response.deviceStatus).toBe(DeviceStatus.EXPIRED);
    expect(response.entitlement.payload.status).toBe('EXPIRED');
  });
});
