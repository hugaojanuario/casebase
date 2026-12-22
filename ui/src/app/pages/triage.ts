import { DecimalPipe, PercentPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { Api, TriageResult, message } from '../api';
import { Icon } from '../icon';

@Component({
  selector: 'app-triage',
  imports: [DecimalPipe, Icon, PercentPipe, RouterLink],
  template: `
    <div class="page">
      <div class="hero">
        <h1>What broke this time?</h1>
        <form class="composer" (submit)="$event.preventDefault(); triage(ticket.value)">
          <textarea #ticket aria-label="Ticket" placeholder="Paste the whole ticket, with the error messages" required></textarea>
          <footer>
            <span role="status">{{ loading() ? 'Analyzing, it may take two minutes…' : model() }}</span>
            <button class="primary icon" aria-label="Triage" [disabled]="loading()"><app-icon name="arrow-up" /></button>
          </footer>
        </form>
        @if (!result() && !loading()) {
          <div class="chips" role="group" aria-label="Examples">
            @for (e of examples; track e.label) {
              <button type="button" (click)="ticket.value = e.text; ticket.focus()">{{ e.label }}</button>
            }
          </div>
        }
        @if (loading()) { <progress aria-label="Analyzing"></progress> }
      </div>
      @if (error()) { <div class="message error" role="alert"><app-icon name="status-error" /><div>{{ error() }}</div></div> }
      @if (result(); as r) {
        <article class="panel detail">
          <span class="lozenges">
            <span class="lozenge progress">{{ r.stack?.toLowerCase() ?? 'unknown stack' }}</span>
            <span class="lozenge">{{ r.latencyMs / 1000 | number: '1.0-1' }} s</span>
            @if (r.cached) { <span class="lozenge">from cache</span> }
          </span>
          @if (r.degraded) {
            <div class="message warning">
              <app-icon name="warning" />
              <div>The server has no diagnosis for this ticket. The cases and files below are still useful, and Claude Code can continue from them.</div>
            </div>
          }
          @if (r.probableCause) {
            <section>
              <h2>Probable cause @if (r.confidence !== null) { <span class="badge">{{ r.confidence | percent }} confidence</span> }</h2>
              <p>{{ r.probableCause }}</p>
            </section>
          }
          <section>
            <h2>Files to check <span class="badge">{{ r.suspectFiles.length }}</span></h2>
            <ul class="files">
              @for (f of r.suspectFiles; track f.path) {
                <li><app-icon name="file" /><span><code>{{ f.path }}</code> <span class="meta">{{ f.reason }}</span></span></li>
              } @empty { <li class="meta">None found.</li> }
            </ul>
          </section>
          <section>
            <h2>Similar cases <span class="badge">{{ r.similarCases.length }}</span></h2>
            <ul class="files">
              @for (c of r.similarCases; track c.id) {
                <li>
                  <app-icon name="check-mark" />
                  <span><a routerLink="/" [queryParams]="{ case: c.id }">{{ c.title }}</a> <span class="meta">{{ c.externalRef }}</span></span>
                </li>
              } @empty { <li class="meta">None found.</li> }
            </ul>
          </section>
        </article>
      }
    </div>
  `,
})
export class Triage {
  private readonly api = inject(Api);
  protected readonly examples = [
    { label: 'Error 500 on export', text: 'The invoice PDF fails with error 500 when the customer has no address.' },
    { label: 'Null pointer', text: 'NullPointerException when saving an owner without a telephone number.' },
    { label: 'Slow report', text: 'The monthly report takes more than five minutes and ends with a timeout.' },
  ];
  protected readonly model = signal('');
  protected readonly result = signal<TriageResult | null>(null);
  protected readonly loading = signal(false);
  protected readonly error = signal('');

  constructor() {
    this.api.triageStatus().subscribe({
      next: (s) => this.model.set(s.chatModel ?? 'Cases and files only'),
      error: () => this.model.set(''),
    });
  }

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
