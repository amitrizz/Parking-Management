import { Injectable, Logger } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import {
  createHash,
  createPrivateKey,
  createPublicKey,
  generateKeyPairSync,
  KeyObject,
  randomUUID,
  sign,
  verify,
} from 'crypto';

export type EntitlementPlan = 'TRIAL_7D' | 'MONTHLY_30D' | 'NONE';
export type EntitlementStatus = 'ACTIVE' | 'EXPIRED' | 'BLOCKED';

export interface EntitlementPayload {
  entitlementId: string;
  deviceRef: string;
  plan: EntitlementPlan;
  status: EntitlementStatus;
  issuedAt: string;
  expiresAt: string;
}

export interface SignedEntitlement {
  payload: EntitlementPayload;
  payloadBase64: string;
  signatureBase64: string;
  publicKeySpkiBase64: string;
}

@Injectable()
export class EntitlementService {
  private readonly logger = new Logger(EntitlementService.name);
  private readonly privateKey: KeyObject;
  private readonly publicKey: KeyObject;
  private readonly publicKeySpkiBase64: string;

  constructor(private readonly configService: ConfigService) {
    const pemFromEnv = this.configService.get<string>('ENTITLEMENT_PRIVATE_KEY_PEM')?.trim();

    if (pemFromEnv) {
      const normalizedPem = pemFromEnv.replace(/\\n/g, '\n');
      this.privateKey = createPrivateKey({ key: normalizedPem, format: 'pem' });
      this.publicKey = createPublicKey(this.privateKey);
    } else {
      // Ephemeral dev fallback when no key is configured in environment
      this.logger.warn(
        'ENTITLEMENT_PRIVATE_KEY_PEM is not set; generating ephemeral Ed25519 keypair for this process.',
      );
      const pair = generateKeyPairSync('ed25519');
      this.privateKey = pair.privateKey;
      this.publicKey = pair.publicKey;
    }

    this.publicKeySpkiBase64 = this.publicKey
      .export({ type: 'spki', format: 'der' })
      .toString('base64');
  }

  hashDeviceFingerprint(rawFingerprint: string): string {
    return createHash('sha256').update(rawFingerprint.trim()).digest('hex');
  }

  getPublicKeySpkiBase64(): string {
    return this.publicKeySpkiBase64;
  }

  signEntitlement(params: {
    deviceFingerprint: string;
    plan: EntitlementPlan;
    status: EntitlementStatus;
    expiresAt: Date;
  }): SignedEntitlement {
    const payload: EntitlementPayload = {
      entitlementId: randomUUID(),
      deviceRef: this.hashDeviceFingerprint(params.deviceFingerprint),
      plan: params.plan,
      status: params.status,
      issuedAt: new Date().toISOString(),
      expiresAt: params.expiresAt.toISOString(),
    };

    const payloadJson = JSON.stringify(payload);
    const payloadBytes = Buffer.from(payloadJson, 'utf8');
    const signatureBytes = sign(null, payloadBytes, this.privateKey);

    return {
      payload,
      payloadBase64: payloadBytes.toString('base64'),
      signatureBase64: signatureBytes.toString('base64'),
      publicKeySpkiBase64: this.publicKeySpkiBase64,
    };
  }

  verifyEntitlement(payloadBase64: string, signatureBase64: string): boolean {
    const payloadBytes = Buffer.from(payloadBase64, 'base64');
    const signatureBytes = Buffer.from(signatureBase64, 'base64');
    return verify(null, payloadBytes, this.publicKey, signatureBytes);
  }
}

