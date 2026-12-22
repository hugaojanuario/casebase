import { HttpInterceptorFn } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';

const STORAGE = 'casebase-api-key';

/** Kept only while the tab is open. */
@Injectable({ providedIn: 'root' })
export class ApiKey {
  readonly value = signal(sessionStorage.getItem(STORAGE) ?? '');

  set(key: string): void {
    sessionStorage.setItem(STORAGE, key);
    this.value.set(key);
  }
}

export const apiKey: HttpInterceptorFn = (request, next) =>
  next(request.clone({ setHeaders: { 'X-API-Key': inject(ApiKey).value() } }));
