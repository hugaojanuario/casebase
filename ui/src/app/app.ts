import { Component, effect, inject, signal, untracked } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

import { Api, Caller } from './api';
import { ApiKey } from './api-key';
import { Avatar } from './avatar';
import { I18n } from './i18n';
import { Icon } from './icon';
import { IconName } from './icons';
import { Photo } from './photo';
import { Settings } from './settings';
import { Text } from './texts';
import { Theme } from './theme';

const NARROW = '(max-width: 56rem)';

const MENU: { title: Text; items: { path: string; label: Text; icon: IconName; triage?: boolean }[] }[] = [
  {
    title: 'Tickets',
    items: [
      { path: '/', label: 'Solved cases', icon: 'search' },
      { path: '/triage', label: 'Triage', icon: 'incident', triage: true },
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
      { path: '/evaluation', label: 'Evaluation', icon: 'chart-bar', triage: true },
    ],
  },
];

@Component({
  selector: 'app-root',
  imports: [Avatar, Icon, RouterLink, RouterLinkActive, RouterOutlet, Settings],
  template: `
    @if (caller(); as c) {
      <header class="topbar">
        <button type="button" class="subtle icon" [attr.aria-label]="t(open() ? 'Collapse menu' : 'Expand menu')"
          [attr.aria-expanded]="open()" (click)="open.set(!open())">
          <app-icon [name]="open() ? 'sidebar-collapse' : 'sidebar-expand'" />
        </button>
        <a class="brand" routerLink="/"><img src="favicon.svg" alt="" width="24" height="24" /><span>casebase</span></a>
        <form class="global-search" role="search" (submit)="$event.preventDefault(); search(query)">
          <app-icon name="search" />
          <input #query type="search" [attr.aria-label]="t('Search solved cases')" [placeholder]="t('Search solved cases')" required />
        </form>
        <a class="button primary create" routerLink="/import"><app-icon name="add" /><span>{{ t('Import') }}</span></a>
        <div class="end">
          <button type="button" class="subtle icon account" popovertarget="account-menu" [attr.aria-label]="t('Your account')"
            [title]="c.name"><app-avatar [name]="c.name" /></button>
          <div #account id="account-menu" class="menu" popover (click)="account.hidePopover()">
            <div class="who">
              <app-avatar [name]="c.name" />
              <div><strong>{{ c.name }}</strong><span class="meta">{{ t(c.admin ? 'Administrator' : 'Personal key') }}</span></div>
            </div>
            <button type="button" class="subtle" (click)="settings.open('profile')"><app-icon name="person" />{{ t('Profile') }}</button>
            <button type="button" class="subtle" (click)="settings.open('language')"><app-icon name="globe" />{{ t('Language') }}</button>
            <button type="button" class="subtle" (click)="settings.open('appearance')"><app-icon name="settings" />{{ t('Settings') }}</button>
            <hr />
            <button type="button" class="subtle" (click)="apiKey.set('')"><app-icon name="log-out" />{{ t('Log out') }}</button>
          </div>
        </div>
      </header>
      <div class="shell">
        @if (open()) {
          <nav class="sidebar" [attr.aria-label]="t('Main')">
            @for (group of menu; track group.title) {
              <h2>{{ t(group.title) }}</h2>
              @for (item of group.items; track item.path) {
                @if (!item.triage || triage()) {
                <a [routerLink]="item.path" routerLinkActive="active" ariaCurrentWhenActive="page"
                  [routerLinkActiveOptions]="{ paths: item.path === '/' ? 'exact' : 'subset', queryParams: 'ignored', fragment: 'ignored', matrixParams: 'ignored' }"
                  (click)="narrow.matches && open.set(false)">
                  <app-icon [name]="item.icon" />{{ t(item.label) }}
                </a>
                }
              }
            }
          </nav>
        }
        <main><router-outlet /></main>
      </div>
      <app-settings #settings [caller]="c" />
    } @else if (!checking()) {
      <main class="login">
        <img src="favicon.svg" alt="" width="40" height="40" />
        <form class="card" (submit)="$event.preventDefault(); apiKey.set(key.value.trim())">
          <h1>{{ t('Log in to casebase') }}</h1>
          <label class="field">
            <span>{{ t('API key') }}</span>
            <input #key type="password" autocomplete="off" required autofocus />
          </label>
          @if (failure()) { <p class="field-error" role="alert"><app-icon name="status-error" />{{ i18n.any(failure()) }}</p> }
          <button class="primary wide">{{ t('Continue') }}</button>
          <p class="hint">{{ t('Ask the administrator for a personal key. The administrator uses the CASEBASE_API_KEY of the server.') }}</p>
        </form>
      </main>
    }
  `,
})
export class App {
  protected readonly i18n = inject(I18n);
  protected readonly t = this.i18n.t;
  protected readonly menu = MENU;
  protected readonly narrow = matchMedia(NARROW);
  protected readonly open = signal(!this.narrow.matches);
  protected readonly apiKey = inject(ApiKey);
  private readonly photo = inject(Photo);
  protected readonly caller = signal<Caller | null>(null);
  /** The triage service is optional. */
  protected readonly triage = signal(false);
  protected readonly checking = signal(false);
  protected readonly failure = signal('');
  private readonly api = inject(Api);
  private readonly router = inject(Router);

  constructor() {
    inject(Theme);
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

  private findTriage(): void {
    this.api.triageStatus().subscribe({ next: () => this.triage.set(true), error: () => this.triage.set(false) });
  }

  private identify(): void {
    this.caller.set(null);
    this.failure.set('');
    if (!this.apiKey.value()) {
      return;
    }
    this.checking.set(true);
    this.api.me().subscribe({
      next: (c) => { this.caller.set(c); this.checking.set(false); this.photo.load(); this.findTriage(); },
      error: (e) => {
        this.failure.set(e.status === 401 ? 'This key is not valid.' : 'The server did not answer.');
        this.checking.set(false);
      },
    });
  }
}
