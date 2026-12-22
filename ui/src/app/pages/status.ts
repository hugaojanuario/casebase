import { DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';

import { Api, Status, TriageStatus, message } from '../api';
import { ConfirmButton } from '../confirm-button';
import { Icon } from '../icon';

@Component({
  selector: 'app-status',
  imports: [ConfirmButton, DecimalPipe, Icon],
  template: `
    <div class="page">
      <div class="page-header">
        <div><h1>Status</h1><p>What the server knows and how it is configured.</p></div>
        <div class="actions"><span class="meta" role="status">{{ notice() }}</span><app-confirm label="Index everything again" (confirmed)="reindex()" /></div>
      </div>
      @if (error()) { <div class="message error" role="alert"><app-icon name="status-error" /><div>{{ error() }}</div></div> }
      @if (status(); as s) {
        <div class="metrics">
          @for (m of metrics; track m.key) {
            <div class="card metric">
              <span>{{ m.label }}</span><strong>{{ s.content[m.key] | number }}</strong>
              @if (m.waiting) {
                <span>
                  @if (s.content[m.waiting]) { <span class="lozenge progress">{{ s.content[m.waiting] | number }} waiting</span> }
                  @else { <span class="lozenge success">All indexed</span> }
                </span>
              }
            </div>
          }
        </div>
        <div class="section">
          <h2>Configuration</h2>
          <p class="meta">Set by environment variables on the server, because it holds secrets.</p>
          <div class="panel scroll">
            <table>
              <thead><tr><th>Setting</th><th>Value</th><th>Variable</th></tr></thead>
              <tbody>
                <tr><td>Search model</td><td>{{ s.embeddingModel ?? 'Off, text search only' }}</td><td><code>EMBEDDING_PROVIDER</code> <code>EMBEDDING_MODEL</code></td></tr>
                <tr><td>Triage model of the server</td><td>{{ triage() ? (triage()!.chatModel ?? 'Off, only the assistants of the team') : 'No answer' }}</td><td><code>CHAT_PROVIDER</code> <code>CHAT_MODEL</code></td></tr>
                <tr><td>Triage of GitHub issues</td><td>{{ triage()?.webhookRepos?.join(', ') || 'Off' }}</td><td><code>GITHUB_WEBHOOK_REPOS</code></td></tr>
                <tr><td>Private repositories</td><td>{{ s.privateGitHost ? 'Token for ' + s.privateGitHost : 'No token' }}</td><td><code>GIT_HOST</code> <code>GIT_TOKEN</code></td></tr>
                <tr><td>Allowed Git servers</td><td>{{ s.gitHosts.join(', ') }}</td><td><code>GIT_ALLOWED_HOSTS</code></td></tr>
                <tr><td>Names masked before saving</td><td>@if (s.redactionTerms) { {{ s.redactionTerms }} } @else { <span class="lozenge warning">None</span> }</td><td><code>CASEBASE_REDACTION_TERMS</code></td></tr>
              </tbody>
            </table>
          </div>
        </div>
      }
    </div>
  `,
})
export class StatusPage {
  private readonly api = inject(Api);
  protected readonly metrics = [
    { label: 'Cases', key: 'cases', waiting: 'casesWaiting' },
    { label: 'Documents', key: 'documents', waiting: 'documentsWaiting' },
    { label: 'Code files', key: 'codeFiles', waiting: 'codeFilesWaiting' },
    { label: 'Repositories', key: 'repositories', waiting: null },
    { label: 'Tables', key: 'tables', waiting: null },
    { label: 'Saved queries', key: 'savedQueries', waiting: null },
  ] as const;
  protected readonly status = signal<Status | null>(null);
  protected readonly triage = signal<TriageStatus | null>(null);
  protected readonly notice = signal('');
  protected readonly error = signal('');

  constructor() {
    this.api.status().subscribe({ next: (s) => this.status.set(s), error: (e) => this.error.set(message(e)) });
    this.api.triageStatus().subscribe({ next: (s) => this.triage.set(s), error: () => this.triage.set(null) });
  }

  protected reindex(): void {
    this.api.reindex().subscribe({
      next: ({ events }) => this.notice.set(`${events} items queued`),
      error: (e) => this.error.set(message(e)),
    });
  }
}
