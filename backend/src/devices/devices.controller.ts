import { Body, Controller, Get, Post, Query, BadRequestException } from '@nestjs/common';
import { DevicesService, DeviceEntitlementResponse } from './devices.service';
import { RegisterDeviceDto } from './dto/register-device.dto';

@Controller('api/v1/devices')
export class DevicesController {
  constructor(private readonly devicesService: DevicesService) {}

  @Post('register')
  async register(@Body() dto: RegisterDeviceDto): Promise<DeviceEntitlementResponse> {
    return this.devicesService.registerDevice(dto.deviceFingerprint);
  }

  @Get('status')
  async status(
    @Query('deviceFingerprint') deviceFingerprint?: string,
  ): Promise<DeviceEntitlementResponse> {
    if (!deviceFingerprint || deviceFingerprint.trim().length < 8) {
      throw new BadRequestException('deviceFingerprint query param is required');
    }
    return this.devicesService.getDeviceStatus(deviceFingerprint);
  }
}

