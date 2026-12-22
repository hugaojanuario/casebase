import { DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';

import { Api, Status, TriageStatus, message } from '../api';
import { ConfirmButton } from '../confirm-button';

@Component({
  selector: 'app-status',
  imports: [ConfirmButton, DecimalPipe],
  template: `
    <h1>Status</h1>
    @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
    @if (status(); as s) {
      <div class="scroll">
        <table>
          <thead><tr><th>Knowledge</th><th>Stored</th><th>Waiting for the index</th></tr></thead>
          <tbody>
            <tr><td>Cases</td><td class="number">{{ s.content.cases | number }}</td><td class="number">{{ s.content.casesWaiting | number }}</td></tr>
            <tr><td>Documents</td><td class="number">{{ s.content.documents | number }}</td><td class="number">{{ s.content.documentsWaiting | number }}</td></tr>
            <tr><td>Code files</td><td class="number">{{ s.content.codeFiles | number }}</td><td class="number">{{ s.content.codeFilesWaiting | number }}</td></tr>
            <tr><td>Repositories</td><td class="number">{{ s.content.repositories | number }}</td><td></td></tr>
            <tr><td>Tables</td><td class="number">{{ s.content.tables | number }}</td><td></td></tr>
            <tr><td>Saved queries</td><td class="number">{{ s.content.savedQueries | number }}</td><td></td></tr>
          </tbody>
        </table>
      </div>
      <p class="actions"><app-confirm label="Index everything again" (confirmed)="reindex()" /> <small role="status">{{ notice() }}</small></p>
      <h2>Configuration</h2>
      <p>Set by environment variables on the server, because it holds secrets.</p>
      <div class="scroll">
        <table>
          <tbody>
            <tr><td>Search model</td><td>{{ s.embeddingModel ?? 'off, text search only' }}</td><td><code>EMBEDDING_MODEL</code></td></tr>
            <tr><td>Triage model of the server</td><td>{{ triage() ? (triage()!.chatModel ?? 'off, only the assistants of the team') : 'no answer' }}</td><td><code>CHAT_PROVIDER, CHAT_MODEL</code></td></tr>
            <tr><td>Triage of GitHub issues</td><td>{{ triage()?.webhookRepos?.join(', ') || 'off' }}</td><td><code>GITHUB_WEBHOOK_REPOS</code></td></tr>
            <tr><td>Private repositories</td><td>{{ s.privateGitHost ? 'token for ' + s.privateGitHost : 'no token' }}</td><td><code>GIT_HOST, GIT_TOKEN</code></td></tr>
            <tr><td>Allowed Git servers</td><td>{{ s.gitHosts.join(', ') }}</td><td><code>GIT_ALLOWED_HOSTS</code></td></tr>
            <tr><td>Names masked before saving</td><td [class.error]="!s.redactionTerms">{{ s.redactionTerms || 'none' }}</td><td><code>CASEBASE_REDACTION_TERMS</code></td></tr>
          </tbody>
        </table>
      </div>
    }
  `,
})
export class StatusPage {
  private readonly api = inject(Api);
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
