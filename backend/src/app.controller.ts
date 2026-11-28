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
}
