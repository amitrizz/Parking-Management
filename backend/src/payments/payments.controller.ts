import { Body, Controller, Get, Headers, Post, Query, Req, Res } from '@nestjs/common';
import { Request, Response } from 'express';
import { PaymentsService } from './payments.service';
import { CreateOrderDto, VerifyPaymentDto } from './dto/payment.dto';

@Controller('api/v1/payments')
export class PaymentsController {
  constructor(private readonly paymentsService: PaymentsService) {}

  @Get('checkout')
  checkoutPage(
    @Query('sessionId') sessionId: string,
    @Query('env') env: string,
    @Res() res: Response,
  ) {
    const mode = env === 'production' ? 'production' : 'sandbox';
    const safeSession = (sessionId || '').replace(/[^a-zA-Z0-9_-]/g, '');
    res.setHeader('Content-Type', 'text/html; charset=utf-8');
    res.send(`<!DOCTYPE html>
<html>
<head>
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Parking Manager Payment</title>
  <script src="https://sdk.cashfree.com/js/v3/cashfree.js"></script>
</head>
<body style="font-family:sans-serif;display:flex;flex-direction:column;align-items:center;justify-content:center;min-height:100vh;margin:0;background:#f8fafc;color:#0f172a;text-align:center;padding:24px;">
  <h2>Cashfree Checkout खुल रहा है…</h2>
  <p>कृपया प्रतीक्षा करें। भुगतान पूरा होने के बाद ऐप पर वापस जाएं।</p>
  <script>
    const cashfree = Cashfree({ mode: "${mode}" });
    cashfree.checkout({
      paymentSessionId: "${safeSession}",
      redirectTarget: "_self"
    });
  </script>
</body>
</html>`);
  }

  @Post('create-order')
  async createOrder(@Body() dto: CreateOrderDto) {
    return this.paymentsService.createOrder(
      dto.deviceFingerprint,
      dto.customerPhone,
      dto.customerEmail,
    );
  }

  @Post('verify')
  async verify(@Body() dto: VerifyPaymentDto) {
    return this.paymentsService.verifyAndActivatePayment(dto);
  }

  @Post('webhook')
  async webhook(
    @Req() req: Request & { rawBody?: Buffer },
    @Headers('x-webhook-signature') signature?: string,
    @Headers('x-webhook-timestamp') timestamp?: string,
  ) {
    const rawBody = req.rawBody ? req.rawBody.toString('utf8') : JSON.stringify(req.body);
    return this.paymentsService.handleWebhook(rawBody, signature, timestamp);
  }
}
