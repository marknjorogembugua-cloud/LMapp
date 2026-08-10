import { Injectable, Logger, type CallHandler, type ExecutionContext, type NestInterceptor } from '@nestjs/common';
import type { Request, Response } from 'express';
import { randomUUID } from 'node:crypto';
import { tap } from 'rxjs/operators';

@Injectable()
export class LoggingInterceptor implements NestInterceptor {
  private readonly logger = new Logger('HTTP');

  intercept(context: ExecutionContext, next: CallHandler) {
    const request = context.switchToHttp().getRequest<Request & { traceId?: string }>();
    const response = context.switchToHttp().getResponse<Response>();

    const traceId = (request.headers['x-trace-id'] as string) || randomUUID();
    request.traceId = traceId;
    response.setHeader('x-trace-id', traceId);

    const start = Date.now();
    const { method, originalUrl } = request;

    return next.handle().pipe(
      tap(() => {
        const durationMs = Date.now() - start;
        this.logger.log(`[${traceId}] ${method} ${originalUrl} ${response.statusCode} ${durationMs}ms`);
      }),
    );
  }
}
