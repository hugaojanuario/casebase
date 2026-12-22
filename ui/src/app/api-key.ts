import { HttpInterceptorFn } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';

const STORAGE = 'casebase-api-key';

/** Kept only while the tab is open. */
@Injectable({ providedIn: 'root' })
export class ApiKey {
  readonly value = signal(sessionStorage.getItem(STORAGE) ?? '');
  /** Changes on every attempt, so the same key can be tried again. */
  readonly attempts = signal(0);

  set(key: string): void {
    sessionStorage.setItem(STORAGE, key);
    this.value.set(key);
    this.attempts.update((n) => n + 1);
  }
}

export const apiKey: HttpInterceptorFn = (request, next) =>
  next(request.clone({ setHeaders: { 'X-API-Key': inject(ApiKey).value() } }));
