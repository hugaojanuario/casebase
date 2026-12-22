import { DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';

import { Api, Status, TriageStatus, message } from '../api';
import { ConfirmButton } from '../confirm-button';
import { Icon } from '../icon';
import { I18n } from '../i18n';

@Component({
  selector: 'app-status',
  imports: [ConfirmButton, DecimalPipe, Icon],
  template: `
    <div class="page">
      <div class="page-header">
        <div><h1>{{ t('Status') }}</h1><p>{{ t('What the server knows and how it is configured.') }}</p></div>
        <div class="actions"><span class="meta" role="status">{{ notice() === null ? '' : t('{0} items queued', notice()) }}</span><app-confirm [label]="t('Index everything again')" (confirmed)="reindex()" /></div>
      </div>
      @if (error()) { <div class="message error" role="alert"><app-icon name="status-error" /><div>{{ i18n.any(error()) }}</div></div> }
      @if (status(); as s) {
        <div class="metrics">
          @for (m of metrics; track m.key) {
            <div class="card metric">
              <span>{{ t(m.label) }}</span><strong>{{ s.content[m.key] | number: undefined: i18n.language() }}</strong>
              @if (m.waiting) {
                <span>
                  @if (s.content[m.waiting]) { <span class="lozenge progress">{{ t('{0} waiting', s.content[m.waiting] | number: undefined: i18n.language()) }}</span> }
                  @else { <span class="lozenge success">{{ t('All indexed') }}</span> }
                </span>
              }
            </div>
          }
        </div>
        <div class="section">
          <h2>{{ t('Configuration') }}</h2>
          <p class="meta">{{ t('Set by environment variables on the server, because it holds secrets.') }}</p>
          <div class="panel scroll">
            <table>
              <thead><tr><th>{{ t('Setting') }}</th><th>{{ t('Value') }}</th><th>{{ t('Variable') }}</th></tr></thead>
              <tbody>
                <tr><td>{{ t('Search model') }}</td><td>{{ s.embeddingModel ?? t('Off, text search only') }}</td><td><code>EMBEDDING_PROVIDER</code> <code>EMBEDDING_MODEL</code></td></tr>
                <tr><td>{{ t('Triage model of the server') }}</td><td>{{ triage() ? (triage()!.chatModel ?? t('Off, only the assistants of the team')) : t('No answer') }}</td><td><code>CHAT_PROVIDER</code> <code>CHAT_MODEL</code></td></tr>
                <tr><td>{{ t('Triage of GitHub issues') }}</td><td>{{ triage()?.webhookRepos?.join(', ') || t('Off') }}</td><td><code>GITHUB_WEBHOOK_REPOS</code></td></tr>
                <tr><td>{{ t('Private repositories') }}</td><td>{{ s.privateGitHost ? t('Token for {0}', s.privateGitHost) : t('No token') }}</td><td><code>GIT_HOST</code> <code>GIT_TOKEN</code></td></tr>
                <tr><td>{{ t('Allowed Git servers') }}</td><td>{{ s.gitHosts.join(', ') }}</td><td><code>GIT_ALLOWED_HOSTS</code></td></tr>
                <tr><td>{{ t('Names masked before saving') }}</td><td>@if (s.redactionTerms) { {{ s.redactionTerms }} } @else { <span class="lozenge warning">{{ t('None') }}</span> }</td><td><code>CASEBASE_REDACTION_TERMS</code></td></tr>
              </tbody>
            </table>
          </div>
        </div>
      }
    </div>
  `,
})
export class StatusPage {
  protected readonly i18n = inject(I18n);
  protected readonly t = this.i18n.t;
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
  protected readonly notice = signal<number | null>(null);
  protected readonly error = signal('');

  constructor() {
    this.api.status().subscribe({ next: (s) => this.status.set(s), error: (e) => this.error.set(message(e)) });
    this.api.triageStatus().subscribe({ next: (s) => this.triage.set(s), error: () => this.triage.set(null) });
  }

  protected reindex(): void {
    this.api.reindex().subscribe({
      next: ({ events }) => this.notice.set(events),
      error: (e) => this.error.set(message(e)),
    });
  }
}
