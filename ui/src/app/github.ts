import { Component, computed, inject, output, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';

import { Api, Github as Connection, GithubRepository, message } from './api';
import { ConfirmButton } from './confirm-button';
import { I18n } from './i18n';
import { Icon } from './icon';

const STATE = 'casebase-github-state';
const PAGE = '/repositories';

/**
 * Connects a GitHub App that belongs to the team. GitHub creates it from a manifest and comes back with a code, then the
 * person installs it and comes back again.
 */
@Component({
  selector: 'app-github',
  imports: [ConfirmButton, Icon],
  template: `
    @if (connection(); as c) {
      <section class="card section">
        @if (c.connected) {
          <div class="github">
            <span class="tile success"><app-icon name="check-mark" /></span>
            <div class="grow"><h3>{{ t('GitHub connected') }}</h3><span class="meta">{{ t('App {0} of {1}', c.slug, c.owner) }}</span></div>
            <div class="actions">
              <button type="button" (click)="toggle()" [attr.aria-expanded]="open()">{{ t('Show repositories') }}</button>
              <a class="button" [href]="c.installUrl"><app-icon name="link-external" />{{ t('Choose on GitHub') }}</a>
              <app-confirm [label]="t('Disconnect')" (confirmed)="disconnect()" />
            </div>
          </div>
        } @else {
          <div class="github">
            <span class="tile"><app-icon name="lock-locked" /></span>
            <div class="grow">
              <h3>{{ t('Connect GitHub') }}</h3>
              <p class="meta">{{ t('To read private repositories, also of organizations. The access is read-only, and you choose the repositories on GitHub.') }}</p>
            </div>
          </div>
          <form class="toolbar" (submit)="$event.preventDefault(); connect(owner.value.trim())">
            <label class="field grow">
              <span>{{ t('Organization that will own the app (optional)') }}</span>
              <input #owner pattern="[A-Za-z0-9\\-]+" maxlength="39" autocomplete="off" />
            </label>
            <button class="primary">{{ t('Connect GitHub') }}</button>
          </form>
          <p class="hint">{{ t('Only if you are an owner of it. Leave it empty in the other cases: you choose the organization in the next step.') }}</p>
        }
        @if (requested()) {
          <div class="message"><app-icon name="information-circle" /><div>{{ t('The request went to the owners of the organization. The repositories appear here after they approve it.') }}</div></div>
        }
        @if (error()) { <div class="message error" role="alert"><app-icon name="status-error" /><div>{{ i18n.any(error()) }}</div></div> }
        @if (open()) {
          @if (loading()) { <p class="meta" role="status">{{ t('Loading…') }}</p> }
          @else if (all().length) {
            <input #filter type="search" [attr.aria-label]="t('Filter by name')" [placeholder]="t('Filter by name')" (input)="text.set(filter.value)" />
            <ul class="picker">
              @for (r of shown(); track r.name) {
                <li>
                  <span class="grow">{{ r.name }}</span>
                  <span class="lozenge">{{ t(r.archived ? 'Archived' : r.hidden ? 'Private' : 'Public') }}</span>
                  <button type="button" [disabled]="r.registered" (click)="add(r)">{{ t(r.registered ? 'Added' : 'Add') }}</button>
                </li>
              }
            </ul>
          } @else if (!error()) {
            <p class="meta">{{ t('No repository yet. Install the app in your account or organization, and choose what it can read.') }}</p>
          }
        }
      </section>
    }
  `,
})
export class Github {
  readonly added = output<void>();
  protected readonly i18n = inject(I18n);
  protected readonly t = this.i18n.t;
  protected readonly connection = signal<Connection | null>(null);
  protected readonly all = signal<GithubRepository[]>([]);
  protected readonly text = signal('');
  protected readonly shown = computed(() => this.all().filter((r) => r.name.toLowerCase().includes(this.text().toLowerCase())));
  protected readonly open = signal(false);
  protected readonly loading = signal(false);
  protected readonly requested = signal(false);
  protected readonly error = signal('');
  private readonly api = inject(Api);
  private readonly router = inject(Router);

  constructor() {
    const query = inject(ActivatedRoute).snapshot.queryParamMap;
    const code = query.get('code');
    const installed = query.get('setup_action');
    if (code || installed) {
      this.router.navigate([PAGE], { replaceUrl: true });
    }
    if (code) {
      this.finish(code, query.get('state'));
      return;
    }
    // Only administrators may see the connection; for the others the card does not appear.
    this.api.github().subscribe({
      next: (c) => {
        this.connection.set(c);
        this.requested.set(installed === 'request');
        if (c.connected && installed && installed !== 'request') {
          this.toggle();
        }
      },
      error: () => this.connection.set(null),
    });
  }

  /** GitHub only takes the manifest from a form, never from a link. */
  protected connect(organization: string): void {
    const state = crypto.getRandomValues(new Uint32Array(4)).join('');
    sessionStorage.setItem(STATE, state);
    const form = document.createElement('form');
    form.method = 'post';
    form.action = `https://github.com/${organization ? `organizations/${organization}/` : ''}settings/apps/new?state=${state}`;
    const manifest = document.createElement('input');
    manifest.type = 'hidden';
    manifest.name = 'manifest';
    manifest.value = JSON.stringify({
      name: `casebase-${state.slice(0, 8)}`,
      url: 'https://github.com/hugaojanuario/casebase',
      redirect_url: location.origin + PAGE,
      setup_url: location.origin + PAGE,
      setup_on_update: true,
      // An app of a person can only reach organizations when it is public. Its key stays in this server anyway.
      public: !organization,
      default_permissions: { contents: 'read', metadata: 'read' },
    });
    form.append(manifest);
    document.body.append(form);
    form.submit();
  }

  protected toggle(): void {
    this.open.update((open) => !open);
    if (!this.open()) {
      return;
    }
    this.loading.set(true);
    this.error.set('');
    this.text.set('');
    this.api.githubRepositories().subscribe({
      next: (all) => { this.all.set(all); this.loading.set(false); },
      error: (e) => { this.error.set(message(e)); this.loading.set(false); },
    });
  }

  protected add(repository: GithubRepository): void {
    this.error.set('');
    this.api.addRepository(repository.url, '').subscribe({
      next: () => {
        this.all.update((all) => all.map((r) => (r === repository ? { ...r, registered: true } : r)));
        this.added.emit();
      },
      error: (e) => this.error.set(message(e)),
    });
  }

  protected disconnect(): void {
    this.api.disconnectGithub().subscribe({
      next: () => { this.connection.set({ connected: false, slug: null, owner: null, installUrl: null }); this.open.set(false); },
      error: (e) => this.error.set(message(e)),
    });
  }

  private finish(code: string, state: string | null): void {
    const expected = sessionStorage.getItem(STATE);
    sessionStorage.removeItem(STATE);
    const failed = (text: string) => {
      this.error.set(text);
      this.api.github().subscribe({ next: (c) => this.connection.set(c) });
    };
    if (!expected || state !== expected) {
      failed('The answer of GitHub does not match this browser. Connect again.');
      return;
    }
    this.api.connectGithub(code).subscribe({
      next: (c) => { this.connection.set(c); location.assign(c.installUrl!); },
      error: (e) => failed(message(e)),
    });
  }
}
