import { ConfigService } from '@nestjs/config';
import { PaymentsService } from './payments.service';
import { EntitlementService } from '../entitlement/entitlement.service';
import { DevicesService } from '../devices/devices.service';
import { PrismaService } from '../prisma/prisma.service';

describe('PaymentsService subscription extension', () => {
  it('extends endAt by 30 days on top of existing active subscription (60 days total for 2 purchases)', async () => {
    const now = Date.now();
    const firstEnd = new Date(now + 30 * 24 * 60 * 60 * 1000);
    let createdSubEnd: Date | null = null;

    const txMock = {
      subscriptionTransaction: {
        findUnique: jest.fn().mockResolvedValue({
          id: 'tx-2',
          deviceId: 'dev-1',
          gatewayOrderId: 'order-2',
          status: 'CREATED',
        }),
        update: jest.fn(),
      },
      appSubscription: {
        findFirst: jest.fn().mockResolvedValue({
          id: 'sub-1',
          deviceId: 'dev-1',
          status: 'ACTIVE',
          endAt: firstEnd,
        }),
        update: jest.fn(),
        create: jest.fn().mockImplementation(({ data }) => {
          createdSubEnd = data.endAt;
          return { id: 'sub-2', ...data };
        }),
      },
      registeredDevice: {
        update: jest.fn(),
      },
    };

    const prismaMock = {
      $transaction: jest.fn().mockImplementation((cb) => cb(txMock)),
    } as unknown as PrismaService;

    const configMock = {
      get: (key: string) => {
        if (key === 'SUBSCRIPTION_DAYS') return '30';
        if (key === 'CASHFREE_APP_ID') return 'cf_test_stub';
        return undefined;
      },
    } as unknown as ConfigService;

    const entitlementService = new EntitlementService(configMock);
    const devicesService = {
      registerDevice: jest.fn(),
      getDeviceStatus: jest.fn(),
    } as unknown as DevicesService;

    const service = new PaymentsService(
      prismaMock,
      configMock,
      entitlementService,
      devicesService,
    );

    await service.activateByOrderId('order-2', 'pay-2');

    expect(createdSubEnd).not.toBeNull();
    const expectedSecondEnd = firstEnd.getTime() + 30 * 24 * 60 * 60 * 1000;
    expect(createdSubEnd!.getTime()).toBe(expectedSecondEnd);
  });
});

