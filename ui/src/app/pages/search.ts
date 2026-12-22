import { Component, inject, signal } from '@angular/core';

import { Api, CaseHit, SolvedCase, message } from '../api';

@Component({
  selector: 'app-search',
  template: `
    <h1>Search solved cases</h1>
    <form (submit)="$event.preventDefault(); search(query.value, stack.value)">
      <input #query aria-label="Symptom" placeholder="Symptom or error message, in Portuguese or English" required />
      <select #stack aria-label="Stack">
        <option value="">Any stack</option>
        @for (s of stacks; track s) { <option [value]="s">{{ s }}</option> }
      </select>
      <button [disabled]="loading()">Search</button>
    </form>
    @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
    @if (hits()?.length === 0) { <p>No similar case.</p> }
    @for (hit of hits(); track hit.id) {
      <article>
        <h2><button class="link" (click)="open(hit.id)">{{ hit.title }}</button></h2>
        <p class="meta">{{ hit.externalRef }} · {{ hit.stack.join(', ') }}</p>
        @if (selected()?.id === hit.id) {
          <h3>Symptom</h3> <pre>{{ selected()!.symptom }}</pre>
          @if (selected()!.rootCause) { <h3>Root cause</h3> <pre>{{ selected()!.rootCause }}</pre> }
          <h3>Solution</h3> <pre>{{ selected()!.solution }}</pre>
          <h3>Changed files</h3> <pre>{{ selected()!.filesChanged.join('\\n') }}</pre>
        } @else {
          <p>{{ hit.summary }}</p>
        }
      </article>
    }
  `,
})
export class Search {
  private readonly api = inject(Api);
  protected readonly stacks = ['java', 'angular', 'php', 'oracle', 'sqlserver', 'postgres'];
  protected readonly hits = signal<CaseHit[] | null>(null);
  protected readonly selected = signal<SolvedCase | null>(null);
  protected readonly loading = signal(false);
  protected readonly error = signal('');

  protected search(query: string, stack: string): void {
    this.loading.set(true);
    this.error.set('');
    this.api.search(query, stack).subscribe({
      next: (hits) => { this.hits.set(hits); this.loading.set(false); },
      error: (e) => { this.error.set(message(e)); this.loading.set(false); },
    });
  }

  protected open(id: string): void {
    this.api.solvedCase(id).subscribe({ next: (c) => this.selected.set(c), error: (e) => this.error.set(message(e)) });
  }
}
