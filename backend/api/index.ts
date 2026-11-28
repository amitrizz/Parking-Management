import 'reflect-metadata';
import { ValidationPipe } from '@nestjs/common';
import { NestFactory } from '@nestjs/core';
import { ExpressAdapter } from '@nestjs/platform-express';
import express from 'express';
import { AppModule } from '../src/app.module';

const server = express();
let isBootstrapped = false;

async function bootstrap() {
  if (isBootstrapped) return;
  const app = await NestFactory.create(AppModule, new ExpressAdapter(server), {
    rawBody: true,
  });
  app.useGlobalPipes(
    new ValidationPipe({
      whitelist: true,
      forbidNonWhitelisted: true,
      transform: true,
    }),
  );
  await app.init();
  isBootstrapped = true;
}

export default async function handler(req: any, res: any) {
  try {
    await bootstrap();
    return server(req, res);
  } catch (err: any) {
    console.error('Vercel handler bootstrap error:', err);
    res.status(500).json({
      error: 'Server initialization failed',
      message: err?.message ?? String(err),
    });
  }
}
