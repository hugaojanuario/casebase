import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';

import { AccessKey, Api, message } from '../api';
import { ConfirmButton } from '../confirm-button';
import { Icon } from '../icon';

@Component({
  selector: 'app-access',
  imports: [ConfirmButton, DatePipe, Icon],
  template: `
    <div class="page">
      <div class="page-header">
        <div><h1>Access</h1><p>Each person has a key. Claude Code uses it to reach this server, and the cases record who wrote them.</p></div>
      </div>
      <form class="toolbar" (submit)="$event.preventDefault(); create(name)">
        <label class="field grow"><span>Name of the person</span><input #name maxlength="120" required /></label>
        <button class="primary"><app-icon name="add" />Create key</button>
      </form>
      @if (error()) { <div class="message error" role="alert"><app-icon name="status-error" /><div>{{ error() }}</div></div> }
      @if (created(); as c) {
        <div class="message" role="status">
          <app-icon name="information-circle" />
          <div>
            <h3>Key of {{ c.name }}</h3>
            <p>Copy it now: it is not shown again. In the terminal of this person, run:</p>
            <pre class="block">{{ c.commands }}</pre>
            <p><button type="button" (click)="copy(c.commands)"><app-icon [name]="copied() ? 'check-mark' : 'copy'" />{{ copied() ? 'Copied' : 'Copy commands' }}</button></p>
          </div>
        </div>
      }
      @if (keys().length) {
        <div class="panel scroll">
          <table>
            <thead><tr><th>Name</th><th>Status</th><th>Created</th><th>Last used</th><th class="end-cell"></th></tr></thead>
            <tbody>
              @for (k of keys(); track k.id) {
                <tr>
                  <td><span class="name"><span class="avatar" aria-hidden="true">{{ k.name.charAt(0).toUpperCase() }}</span><span>{{ k.name }}</span></span></td>
                  <td>
                    @if (k.revokedAt) { <span class="lozenge danger" [title]="k.revokedAt | date: 'medium'">Revoked</span> }
                    @else { <span class="lozenge success">Active</span> }
                  </td>
                  <td>{{ k.createdAt | date: 'mediumDate' }}</td>
                  <td>{{ k.lastUsedAt ? (k.lastUsedAt | date: 'short') : 'Never' }}</td>
                  <td class="end-cell">@if (!k.revokedAt) { <app-confirm label="Revoke" (confirmed)="revoke(k.id)" /> }</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      } @else {
        <div class="empty"><app-icon name="people-group" /><h2>No personal key yet</h2><p>Create one for each person of the team.</p></div>
      }
    </div>
  `,
})
export class Access {
  private readonly api = inject(Api);
  protected readonly keys = signal<AccessKey[]>([]);
  protected readonly created = signal<{ name: string; commands: string } | null>(null);
  protected readonly copied = signal(false);
  protected readonly error = signal('');

  constructor() {
    this.load();
  }

  protected create(input: HTMLInputElement): void {
    this.error.set('');
    this.api.createKey(input.value).subscribe({
      next: ({ name, key }) => {
        const add = (server: string, path: string) =>
          `claude mcp add --scope user --transport http ${server} ${location.origin}/api/${path}/mcp --header "X-API-Key: ${key}"`;
        this.created.set({ name, commands: `${add('casebase', 'knowledge')}\n${add('casebase-triage', 'triage')}` });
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
