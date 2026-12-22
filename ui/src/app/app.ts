import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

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
        <a routerLink="/evaluation" routerLinkActive="active">Evaluation</a>
      </nav>
      <input #key type="password" aria-label="API key" placeholder="API key" autocomplete="off"
        [value]="apiKey.value()" (input)="apiKey.set(key.value)" />
    </header>
    <main><router-outlet /></main>
  `,
})
export class App {
  protected readonly apiKey = inject(ApiKey);
}
