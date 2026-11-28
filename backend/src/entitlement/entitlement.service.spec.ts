import { ConfigService } from '@nestjs/config';
import { EntitlementService } from './entitlement.service';

describe('EntitlementService', () => {
  let service: EntitlementService;

  beforeEach(() => {
    const configService = {
      get: () => undefined,
    } as unknown as ConfigService;
    service = new EntitlementService(configService);
  });

  it('signs and verifies an entitlement payload', () => {
    const expiresAt = new Date(Date.now() + 7 * 24 * 60 * 60 * 1000);
    const signed = service.signEntitlement({
      deviceFingerprint: 'android-device-123456',
      plan: 'TRIAL_7D',
      status: 'ACTIVE',
      expiresAt,
    });

    expect(signed.payload.plan).toBe('TRIAL_7D');
    expect(signed.payload.status).toBe('ACTIVE');
    expect(
      service.verifyEntitlement(signed.payloadBase64, signed.signatureBase64),
    ).toBe(true);
  });

  it('rejects tampered entitlement payload', () => {
    const signed = service.signEntitlement({
      deviceFingerprint: 'android-device-123456',
      plan: 'TRIAL_7D',
      status: 'ACTIVE',
      expiresAt: new Date(Date.now() + 86400000),
    });

    const tamperedPayload = Buffer.from(
      JSON.stringify({ ...signed.payload, plan: 'MONTHLY_30D' }),
      'utf8',
    ).toString('base64');

    expect(service.verifyEntitlement(tamperedPayload, signed.signatureBase64)).toBe(false);
  });
});

