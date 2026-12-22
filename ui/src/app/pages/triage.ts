import { DecimalPipe, PercentPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';

import { Api, TriageResult, message } from '../api';

@Component({
  selector: 'app-triage',
  imports: [DecimalPipe, PercentPipe],
  template: `
    <h1>Triage a ticket</h1>
    <form class="column" (submit)="$event.preventDefault(); triage(ticket.value)">
      <textarea #ticket rows="8" aria-label="Ticket" placeholder="The whole ticket, with error messages" required></textarea>
      <button [disabled]="loading()">{{ loading() ? 'Analyzing, it may take two minutes…' : 'Triage' }}</button>
    </form>
    @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
    @if (result(); as r) {
      <article>
        <p class="meta">
          {{ r.stack ?? 'unknown stack' }} · {{ r.latencyMs / 1000 | number: '1.0-1' }} s
          @if (r.cached) { · from cache }
        </p>
        @if (r.degraded) { <p class="error">The language model did not answer. Only cases and files are available.</p> }
        @if (r.probableCause) {
          <h2>Probable cause @if (r.confidence !== null) { <small>{{ r.confidence | percent }} confidence</small> }</h2>
          <p>{{ r.probableCause }}</p>
        }
        <h2>Files to check</h2>
        <ul>@for (f of r.suspectFiles; track f.path) { <li><code>{{ f.path }}</code> <small>{{ f.reason }}</small></li> }</ul>
        <h2>Similar cases</h2>
        <ul>@for (c of r.similarCases; track c.id) { <li>{{ c.title }} <small>{{ c.externalRef }}</small></li> }</ul>
      </article>
    }
  `,
})
export class Triage {
  private readonly api = inject(Api);
  protected readonly result = signal<TriageResult | null>(null);
  protected readonly loading = signal(false);
  protected readonly error = signal('');

  protected triage(description: string): void {
    this.loading.set(true);
    this.error.set('');
    this.result.set(null);
    this.api.triage(description).subscribe({
      next: (r) => { this.result.set(r); this.loading.set(false); },
      error: (e) => { this.error.set(message(e)); this.loading.set(false); },
    });
  }
}
