import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';

import { AccessKey, Api, message } from '../api';
import { ConfirmButton } from '../confirm-button';
import { Icon } from '../icon';
import { I18n } from '../i18n';

@Component({
  selector: 'app-access',
  imports: [ConfirmButton, DatePipe, Icon],
  template: `
    <div class="page">
      <div class="page-header">
        <div><h1>{{ t('Access') }}</h1><p>{{ t('Each person has a key. Claude Code uses it to reach this server, and the cases record who wrote them.') }}</p></div>
      </div>
      <form class="toolbar" (submit)="$event.preventDefault(); create(name)">
        <label class="field grow"><span>{{ t('Name of the person') }}</span><input #name maxlength="120" required /></label>
        <button class="primary"><app-icon name="add" />{{ t('Create key') }}</button>
      </form>
      @if (error()) { <div class="message error" role="alert"><app-icon name="status-error" /><div>{{ i18n.any(error()) }}</div></div> }
      @if (created(); as c) {
        <div class="message" role="status">
          <app-icon name="information-circle" />
          <div>
            <h3>{{ t('Key of {0}', c.name) }}</h3>
            <p>{{ t('Copy it now: it is not shown again. In the terminal of this person, run:') }}</p>
            <pre class="block">{{ c.commands }}</pre>
            <p><button type="button" (click)="copy(c.commands)"><app-icon [name]="copied() ? 'check-mark' : 'copy'" />{{ t(copied() ? 'Copied' : 'Copy commands') }}</button></p>
          </div>
        </div>
      }
      @if (keys().length) {
        <div class="panel scroll">
          <table>
            <thead><tr><th>{{ t('Name') }}</th><th>{{ t('Status') }}</th><th>{{ t('Created') }}</th><th>{{ t('Last used') }}</th><th class="end-cell"></th></tr></thead>
            <tbody>
              @for (k of keys(); track k.id) {
                <tr>
                  <td><span class="name"><span class="avatar" aria-hidden="true">{{ k.name.charAt(0).toUpperCase() }}</span><span>{{ k.name }}</span></span></td>
                  <td>
                    @if (k.revokedAt) { <span class="lozenge danger" [title]="k.revokedAt | date: 'medium': undefined: i18n.language()">{{ t('Revoked') }}</span> }
                    @else { <span class="lozenge success">{{ t('Active') }}</span> }
                  </td>
                  <td>{{ k.createdAt | date: 'mediumDate': undefined: i18n.language() }}</td>
                  <td>{{ k.lastUsedAt ? (k.lastUsedAt | date: 'short': undefined: i18n.language()) : t('Never') }}</td>
                  <td class="end-cell">@if (!k.revokedAt) { <app-confirm [label]="t('Revoke')" (confirmed)="revoke(k.id)" /> }</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      } @else {
        <div class="empty"><app-icon name="people-group" /><h2>{{ t('No personal key yet') }}</h2><p>{{ t('Create one for each person of the team.') }}</p></div>
      }
    </div>
  `,
})
export class Access {
  protected readonly i18n = inject(I18n);
  protected readonly t = this.i18n.t;
  private readonly api = inject(Api);
  protected readonly keys = signal<AccessKey[]>([]);
  protected readonly created = signal<{ name: string; commands: string } | null>(null);
  protected readonly copied = signal(false);
  protected readonly error = signal('');

  private readonly triage = signal(false);

  constructor() {
    this.api.triageStatus().subscribe({ next: () => this.triage.set(true), error: () => this.triage.set(false) });
    this.load();
  }

  protected create(input: HTMLInputElement): void {
    this.error.set('');
    this.api.createKey(input.value).subscribe({
      next: ({ name, key }) => {
        const add = (server: string, path: string) =>
          `claude mcp add --scope user --transport http ${server} ${location.origin}/api/${path}/mcp --header "X-API-Key: ${key}"`;
        this.created.set({ name, commands: [add('casebase', 'knowledge'), ...(this.triage() ? [add('casebase-triage', 'triage')] : [])].join('\n') });
        this.copied.set(false);
        input.value = '';
        this.load();
      },
      error: (e) => this.error.set(message(e)),
    });
  }

  protected revoke(id: string): void {
    this.api.revokeKey(id).subscribe({ next: () => this.load(), error: (e) => this.error.set(message(e)) });
  }

  protected copy(text: string): void {
    navigator.clipboard?.writeText(text).then(() => this.copied.set(true));
  }

  private load(): void {
    this.api.keys().subscribe({ next: (p) => this.keys.set(p.content), error: (e) => this.error.set(message(e)) });
  }
}
