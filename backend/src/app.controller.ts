import { Controller, Get } from '@nestjs/common';
import { PrismaService } from './prisma/prisma.service';

@Controller()
export class AppController {
  constructor(private readonly prisma: PrismaService) {}

  @Get()
  root() {
    return {
      status: 'ok',
      service: 'parking-licensing-backend',
      timestamp: new Date().toISOString(),
    };
  }

  @Get('health')
  async health() {
    try {
      await this.prisma.$queryRawUnsafe('SELECT 1');
      return { status: 'ok', db: 'connected' };
    } catch (err) {
      return {
        status: 'degraded',
        db: 'error',
        error: (err as Error).message,
      };
    }
  }

  @Get('api/v1/app/version')
  appVersion() {
    return {
      latestVersionCode: Number(process.env.APP_LATEST_VERSION_CODE ?? '2'),
      latestVersionName: process.env.APP_LATEST_VERSION_NAME ?? '1.1.0',
      apkUrl:
        process.env.APP_UPDATE_APK_URL ??
        'https://github.com/amitrizz/Parking-Management/raw/main/releases/parking-manager.apk',
      releaseNotes:
        process.env.APP_UPDATE_NOTES ??
        'नया UI और बेहतर प्रदर्शन उपलब्ध है। कृपया ऐप अपडेट करें।',
      forceUpdate: process.env.APP_FORCE_UPDATE === 'true',
    };
  }
}
