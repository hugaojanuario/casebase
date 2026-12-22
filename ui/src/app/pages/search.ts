import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';

import { Api, CaseHit, CaseSummary, SolvedCase, message } from '../api';
import { Icon } from '../icon';
import { I18n } from '../i18n';

type Row = Pick<CaseHit, 'id' | 'title' | 'externalRef' | 'stack'> & { summary?: string };

/** The address holds the search and the open case, so both can be shared and survive a reload. */
@Component({
  selector: 'app-search',
  imports: [Icon],
  template: `
    <div class="page">
      @if (query() || selected()) {
        <div class="page-header"><h1>{{ t('Solved cases') }}</h1></div>
        <form class="toolbar" (submit)="$event.preventDefault(); search(text.value, stack())">
          <div class="search grow">
            <app-icon name="search" />
            <input #text type="search" [attr.aria-label]="t('Symptom')" [placeholder]="t('Symptom or error message')" required [value]="query()" />
          </div>
          <select class="short" [attr.aria-label]="t('Stack')" #chosen (change)="search(text.value || query(), chosen.value)">
            <option value="" [selected]="!stack()">{{ t('Any stack') }}</option>
            @for (s of stacks; track s) { <option [value]="s" [selected]="s === stack()">{{ s }}</option> }
          </select>
          <button class="primary" [disabled]="loading()">{{ t('Search') }}</button>
        </form>
      } @else {
        <div class="hero">
          <h1>{{ t('Has this happened before?') }}</h1>
          <form class="composer short" (submit)="$event.preventDefault(); search(first.value, stack())">
            <textarea #first [attr.aria-label]="t('Symptom')" [placeholder]="t('Symptom or error message, in Portuguese or English')" required
              (keydown.enter)="$event.preventDefault(); first.value.trim() && search(first.value, stack())"></textarea>
            <footer>
              <span>{{ stack() || t('Any stack') }}</span>
              <button class="primary icon" [attr.aria-label]="t('Search')"><app-icon name="arrow-up" /></button>
            </footer>
          </form>
          <div class="chips" role="group" [attr.aria-label]="t('Stack')">
            @for (s of stacks; track s) {
              <button type="button" [attr.aria-pressed]="stack() === s" (click)="stack.set(stack() === s ? '' : s)">{{ s }}</button>
            }
          </div>
        </div>
      }
      @if (error()) { <div class="message error" role="alert"><app-icon name="status-error" /><div>{{ i18n.any(error()) }}</div></div> }
      @if (rows().length) {
        <div class="section">
          <h2>{{ t(query() ? 'Results' : 'Recent cases') }} <span class="badge">{{ rows().length }}</span></h2>
          <div class="split" [class.open]="selected()">
            <ul class="rows panel">
              @for (row of rows(); track row.id) {
                <li>
                  <button type="button" class="row" [class.active]="selected()?.id === row.id" (click)="show(row.id)">
                    <span class="tile success"><app-icon name="check-mark" /></span>
                    <span>
                      <strong>{{ row.title }}</strong>
                      @if (row.summary && !selected()) { <span class="summary">{{ row.summary }}</span> }
                      <span class="lozenges">
                        @if (row.externalRef) { <span class="meta">{{ row.externalRef }}</span> }
                        @for (s of row.stack; track s) { <span class="lozenge">{{ s.toLowerCase() }}</span> }
                      </span>
                    </span>
                  </button>
                </li>
              }
            </ul>
            @if (selected(); as c) {
              <article class="panel detail">
                <header>
                  <div><span class="lozenge success">{{ t('Solved') }}</span><h1>{{ c.title }}</h1></div>
                  <button type="button" class="subtle icon" [attr.aria-label]="t('Close')" (click)="show(null)"><app-icon name="cross" /></button>
                </header>
                <section><h3>{{ t('Symptom') }}</h3><pre class="prose">{{ c.symptom }}</pre></section>
                @if (c.rootCause) { <section><h3>{{ t('Root cause') }}</h3><pre class="prose">{{ c.rootCause }}</pre></section> }
                <section><h3>{{ t('Solution') }}</h3><pre class="prose">{{ c.solution }}</pre></section>
                @if (c.filesChanged.length) {
                  <section>
                    <h3>{{ t('Changed files') }} <span class="badge">{{ c.filesChanged.length }}</span></h3>
                    <ul class="files">
                      @for (f of c.filesChanged; track f) { <li><app-icon name="file" /><span><code>{{ f }}</code></span></li> }
                    </ul>
                  </section>
                }
              </article>
            }
          </div>
        </div>
      } @else if (query() && !loading() && !error()) {
        <div class="empty"><app-icon name="search" /><h2>{{ t('No similar case') }}</h2><p>{{ t('Try other words, or remove the stack.') }}</p></div>
      }
    </div>
  `,
})
export class Search {
  protected readonly i18n = inject(I18n);
  protected readonly t = this.i18n.t;
  private readonly api = inject(Api);
  private readonly router = inject(Router);
  protected readonly stacks = ['java', 'angular', 'php', 'oracle', 'sqlserver', 'postgres'];
  protected readonly query = signal('');
  protected readonly stack = signal('');
  protected readonly rows = signal<Row[]>([]);
  protected readonly selected = signal<SolvedCase | null>(null);
  protected readonly loading = signal(false);
  protected readonly error = signal('');
  private loaded: string | null = null;

  constructor() {
    inject(ActivatedRoute).queryParamMap.pipe(takeUntilDestroyed()).subscribe((params) => {
      this.query.set(params.get('q') ?? '');
      this.stack.set(params.get('stack') ?? '');
      this.load();
      this.open(params.get('case'));
    });
  }

  protected search(q: string, stack: string): void {
    this.router.navigate([], { queryParams: { q, stack: stack || null } });
  }

  protected show(id: string | null): void {
    this.router.navigate([], { queryParams: { case: id }, queryParamsHandling: 'merge' });
  }

  private load(): void {
    const wanted = JSON.stringify([this.query(), this.stack()]);
    if (wanted === this.loaded) {
      return;
    }
    this.loaded = wanted;
    this.loading.set(true);
    this.error.set('');
    this.rows.set([]);
    const show = (rows: Row[]) => {
      if (wanted === this.loaded) {
        this.rows.set(rows);
        this.loading.set(false);
      }
    };
    const error = (e: Parameters<typeof message>[0]) => { this.error.set(message(e)); this.loading.set(false); };
    if (this.query()) {
      this.api.search(this.query(), this.stack()).subscribe({ next: show, error });
    } else {
      this.api.cases().subscribe({ next: (p: { content: CaseSummary[] }) => show(p.content), error });
    }
  }

  private open(id: string | null): void {
    if (!id) {
      this.selected.set(null);
    } else if (id !== this.selected()?.id) {
      this.api.solvedCase(id).subscribe({ next: (c) => this.selected.set(c), error: (e) => this.error.set(message(e)) });
    }
  }
}
