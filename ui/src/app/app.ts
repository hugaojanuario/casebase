import { Component, computed, effect, inject, signal, untracked } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

import { Api, Caller } from './api';
import { ApiKey } from './api-key';
import { Icon } from './icon';
import { IconName } from './icons';
import { Theme } from './theme';

const NARROW = '(max-width: 56rem)';

const MENU: { title: string; items: { path: string; label: string; icon: IconName }[] }[] = [
  {
    title: 'Tickets',
    items: [
      { path: '/', label: 'Solved cases', icon: 'search' },
      { path: '/triage', label: 'Triage', icon: 'incident' },
    ],
  },
  {
    title: 'Knowledge',
    items: [
      { path: '/import', label: 'Import', icon: 'upload' },
      { path: '/repositories', label: 'Repositories', icon: 'branch' },
      { path: '/modules', label: 'Modules', icon: 'component' },
    ],
  },
  {
    title: 'Administration',
    items: [
      { path: '/access', label: 'Access', icon: 'people-group' },
      { path: '/status', label: 'Status', icon: 'pulse' },
      { path: '/evaluation', label: 'Evaluation', icon: 'chart-bar' },
    ],
  },
];

@Component({
  selector: 'app-root',
  imports: [Icon, RouterLink, RouterLinkActive, RouterOutlet],
  template: `
    @if (caller(); as c) {
      <header class="topbar">
        <button type="button" class="subtle icon" [attr.aria-label]="open() ? 'Collapse menu' : 'Expand menu'"
          [attr.aria-expanded]="open()" (click)="open.set(!open())">
          <app-icon [name]="open() ? 'sidebar-collapse' : 'sidebar-expand'" />
        </button>
        <a class="brand" routerLink="/"><img src="favicon.svg" alt="" width="24" height="24" /><span>casebase</span></a>
        <form class="global-search" role="search" (submit)="$event.preventDefault(); search(query)">
          <app-icon name="search" />
          <input #query type="search" aria-label="Search solved cases" placeholder="Search solved cases" required />
        </form>
        <a class="button primary create" routerLink="/import"><app-icon name="add" /><span>Import</span></a>
        <div class="end">
          <button type="button" class="subtle icon" [attr.aria-label]="theme.dark() ? 'Use light theme' : 'Use dark theme'"
            (click)="theme.toggle()"><app-icon name="theme" /></button>
          <span class="avatar" [title]="c.name">{{ initials() }}</span>
          <button type="button" class="subtle icon" aria-label="Leave" title="Leave" (click)="apiKey.set('')">
            <app-icon name="log-out" />
          </button>
        </div>
      </header>
      <div class="shell">
        @if (open()) {
          <nav class="sidebar" aria-label="Main">
            @for (group of menu; track group.title) {
              <h2>{{ group.title }}</h2>
              @for (item of group.items; track item.path) {
                <a [routerLink]="item.path" routerLinkActive="active" ariaCurrentWhenActive="page"
                  [routerLinkActiveOptions]="{ paths: item.path === '/' ? 'exact' : 'subset', queryParams: 'ignored', fragment: 'ignored', matrixParams: 'ignored' }"
                  (click)="narrow.matches && open.set(false)">
                  <app-icon [name]="item.icon" />{{ item.label }}
                </a>
              }
            }
          </nav>
        }
        <main><router-outlet /></main>
      </div>
    } @else if (!checking()) {
      <main class="login">
        <img src="favicon.svg" alt="" width="40" height="40" />
        <form class="card" (submit)="$event.preventDefault(); apiKey.set(key.value.trim())">
          <h1>Log in to casebase</h1>
          <label class="field">
            <span>API key</span>
            <input #key type="password" autocomplete="off" required autofocus />
          </label>
          @if (failure()) { <p class="field-error" role="alert"><app-icon name="status-error" />{{ failure() }}</p> }
          <button class="primary wide">Continue</button>
          <p class="hint">Ask the administrator for a personal key. The administrator uses the <code>CASEBASE_API_KEY</code> of the server.</p>
        </form>
      </main>
    }
  `,
})
export class App {
  protected readonly menu = MENU;
  protected readonly narrow = matchMedia(NARROW);
  protected readonly open = signal(!this.narrow.matches);
  protected readonly apiKey = inject(ApiKey);
  protected readonly theme = inject(Theme);
  protected readonly caller = signal<Caller | null>(null);
  protected readonly checking = signal(false);
  protected readonly failure = signal('');
  protected readonly initials = computed(() =>
    (this.caller()?.name ?? '').split(/\s+/).slice(0, 2).map((word) => word.charAt(0).toUpperCase()).join(''));
  private readonly api = inject(Api);
  private readonly router = inject(Router);

  constructor() {
    effect(() => {
      this.apiKey.value();
      this.apiKey.attempts();
      untracked(() => this.identify());
    });
  }

  protected search(input: HTMLInputElement): void {
    this.router.navigate(['/'], { queryParams: { q: input.value } });
    input.value = '';
  }

  private identify(): void {
    this.caller.set(null);
    this.failure.set('');
    if (!this.apiKey.value()) {
      return;
    }
    this.checking.set(true);
    this.api.me().subscribe({
      next: (c) => { this.caller.set(c); this.checking.set(false); },
      error: (e) => {
        this.failure.set(e.status === 401 ? 'This key is not valid.' : 'The server did not answer.');
        this.checking.set(false);
      },
    });
  }
}
