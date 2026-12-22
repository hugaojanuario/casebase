import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';

import { AccessKey, Api, message } from '../api';
import { ConfirmButton } from '../confirm-button';

@Component({
  selector: 'app-access',
  imports: [ConfirmButton, DatePipe],
  template: `
    <h1>Access</h1>
    <p>Each person has a key. Claude Code uses it to reach this server, and the cases record who wrote them.</p>
    <form (submit)="$event.preventDefault(); create(name)">
      <input #name aria-label="Name" placeholder="Name of the person" maxlength="120" required />
      <button>Create key</button>
    </form>
    @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
    @if (created(); as c) {
      <article>
        <h2>Key of {{ c.name }}</h2>
        <p>Copy it now: it is not shown again. In the terminal of this person, run:</p>
        <pre>{{ c.commands }}</pre>
        <p><button type="button" (click)="copy(c.commands)">{{ copied() ? 'Copied' : 'Copy commands' }}</button></p>
      </article>
    }
    @if (keys().length) {
      <div class="scroll">
        <table>
          <thead><tr><th>Name</th><th>Created</th><th>Last used</th><th></th></tr></thead>
          <tbody>
            @for (k of keys(); track k.id) {
              <tr>
                <td>{{ k.name }}</td><td>{{ k.createdAt | date: 'short' }}</td>
                <td>{{ k.lastUsedAt ? (k.lastUsedAt | date: 'short') : 'never' }}</td>
                <td>
                  @if (k.revokedAt) { revoked {{ k.revokedAt | date: 'short' }} }
                  @else { <app-confirm label="Revoke" (confirmed)="revoke(k.id)" /> }
                </td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    }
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
