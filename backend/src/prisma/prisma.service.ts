import { Injectable, Logger, OnModuleDestroy, OnModuleInit } from '@nestjs/common';
import { PrismaClient } from '@prisma/client';

function resolveDatabaseUrl(): string {
  const envUrl = process.env.DATABASE_URL?.trim();
  if (process.env.VERCEL) {
    if (!envUrl || !envUrl.startsWith('file:/tmp')) {
      return 'file:/tmp/dev.db';
    }
    return envUrl;
  }
  return envUrl && envUrl.startsWith('file:') ? envUrl : 'file:./dev.db';
}

@Injectable()
export class PrismaService
  extends PrismaClient
  implements OnModuleInit, OnModuleDestroy
{
  private readonly logger = new Logger(PrismaService.name);
  private readonly resolvedUrl: string;

  constructor() {
    const url = resolveDatabaseUrl();
    super({
      datasources: {
        db: { url },
      },
    });
    this.resolvedUrl = url;
  }

  async onModuleInit(): Promise<void> {
    try {
      await this.$connect();
      if (this.resolvedUrl.startsWith('file:')) {
        await this.ensureSqliteSchema();
      }
    } catch (err) {
      this.logger.warn(
        `Prisma startup warning (${this.resolvedUrl}): ${(err as Error).message}`,
      );
    }
  }

  private async ensureSqliteSchema(): Promise<void> {
    await this.$executeRawUnsafe(`
      CREATE TABLE IF NOT EXISTS "registered_devices" (
        "id" TEXT NOT NULL PRIMARY KEY,
        "device_fingerprint" TEXT NOT NULL,
        "first_registered_at" DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
        "trial_start_at" DATETIME NOT NULL,
        "trial_end_at" DATETIME NOT NULL,
        "device_status" TEXT NOT NULL DEFAULT 'TRIAL',
        "last_verified_at" DATETIME,
        "created_at" DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
      );
    `);
    await this.$executeRawUnsafe(`
      CREATE UNIQUE INDEX IF NOT EXISTS "registered_devices_device_fingerprint_key"
      ON "registered_devices"("device_fingerprint");
    `);
    await this.$executeRawUnsafe(`
      CREATE TABLE IF NOT EXISTS "app_subscriptions" (
        "id" TEXT NOT NULL PRIMARY KEY,
        "device_id" TEXT NOT NULL,
        "plan_type" TEXT NOT NULL DEFAULT 'MONTHLY_30D',
        "start_at" DATETIME NOT NULL,
        "end_at" DATETIME NOT NULL,
        "status" TEXT NOT NULL DEFAULT 'ACTIVE',
        "created_at" DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
        CONSTRAINT "app_subscriptions_device_id_fkey"
          FOREIGN KEY ("device_id") REFERENCES "registered_devices" ("id")
          ON DELETE CASCADE ON UPDATE CASCADE
      );
    `);
    await this.$executeRawUnsafe(`
      CREATE INDEX IF NOT EXISTS "app_subscriptions_device_id_status_idx"
      ON "app_subscriptions"("device_id", "status");
    `);
    await this.$executeRawUnsafe(`
      CREATE TABLE IF NOT EXISTS "subscription_transactions" (
        "id" TEXT NOT NULL PRIMARY KEY,
        "device_id" TEXT NOT NULL,
        "subscription_id" TEXT,
        "gateway_order_id" TEXT NOT NULL,
        "gateway_payment_id" TEXT,
        "amount" INTEGER NOT NULL,
        "status" TEXT NOT NULL DEFAULT 'CREATED',
        "verified_at" DATETIME,
        "created_at" DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
        CONSTRAINT "subscription_transactions_device_id_fkey"
          FOREIGN KEY ("device_id") REFERENCES "registered_devices" ("id")
          ON DELETE CASCADE ON UPDATE CASCADE,
        CONSTRAINT "subscription_transactions_subscription_id_fkey"
          FOREIGN KEY ("subscription_id") REFERENCES "app_subscriptions" ("id")
          ON DELETE SET NULL ON UPDATE CASCADE
      );
    `);
    await this.$executeRawUnsafe(`
      CREATE UNIQUE INDEX IF NOT EXISTS "subscription_transactions_gateway_order_id_key"
      ON "subscription_transactions"("gateway_order_id");
    `);
    await this.$executeRawUnsafe(`
      CREATE INDEX IF NOT EXISTS "subscription_transactions_device_id_idx"
      ON "subscription_transactions"("device_id");
    `);
  }

  async onModuleDestroy(): Promise<void> {
    await this.$disconnect();
  }
}
