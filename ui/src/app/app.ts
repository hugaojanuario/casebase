import { Component, effect, inject, signal, untracked } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

import { Api, Caller } from './api';
import { ApiKey } from './api-key';

@Component({
  selector: 'app-root',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  template: `
    <header>
      <strong>casebase</strong>
      <nav>
        <a routerLink="/" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }">Search</a>
        <a routerLink="/triage" routerLinkActive="active">Triage</a>
        <a routerLink="/import" routerLinkActive="active">Import</a>
        <a routerLink="/repositories" routerLinkActive="active">Repositories</a>
        <a routerLink="/modules" routerLinkActive="active">Modules</a>
        <a routerLink="/access" routerLinkActive="active">Access</a>
        <a routerLink="/status" routerLinkActive="active">Status</a>
        <a routerLink="/evaluation" routerLinkActive="active">Evaluation</a>
      </nav>
      <form class="key" (submit)="$event.preventDefault(); apiKey.set(key.value)">
        <input #key type="password" aria-label="API key" placeholder="API key" autocomplete="off" [value]="apiKey.value()" />
        <button>Enter</button>
      </form>
      <small>{{ caller()?.name ?? (apiKey.value() ? 'invalid key' : '') }}</small>
    </header>
    <main>
      @if (caller()) {
        <router-outlet />
      } @else {
        <h1>Enter your API key</h1>
        <p>Ask the administrator for a personal key. The administrator uses the CASEBASE_API_KEY of the server.</p>
        @if (offline()) { <p class="error" role="alert">The server did not answer.</p> }
      }
    </main>
  `,
})
export class App {
  protected readonly apiKey = inject(ApiKey);
  protected readonly caller = signal<Caller | null>(null);
  protected readonly offline = signal(false);
  private readonly api = inject(Api);

  constructor() {
    effect(() => {
      const key = this.apiKey.value();
      untracked(() => this.identify(key));
    });
  }

  private identify(key: string): void {
    this.caller.set(null);
    this.offline.set(false);
    if (key) {
      this.api.me().subscribe({ next: (c) => this.caller.set(c), error: (e) => this.offline.set(e.status !== 401) });
    }
  }
}
