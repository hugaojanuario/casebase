import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { catchError, concatMap, from, map, of } from 'rxjs';

import { Api, CaseSummary, DocumentSummary, message } from '../api';
import { ConfirmButton } from '../confirm-button';
import { Icon } from '../icon';
import { I18n } from '../i18n';

interface Result {
  path: string;
  title?: string;
  error?: string;
}

type Kind = 'cases' | 'documents';

@Component({
  selector: 'app-import',
  imports: [ConfirmButton, Icon, RouterLink],
  template: `
    <div class="page">
      <div class="page-header">
        <div>
          <h1>{{ t('Import') }}</h1>
          <p>{{ t('Any Markdown is accepted, and headings such as Problema, Causa and Solução improve the result. Importing the same path again updates it.') }}</p>
        </div>
      </div>
      <fieldset class="choices" [attr.aria-label]="t('What the files are')">
        <label class="choice">
          <input type="radio" name="kind" [checked]="kind() === 'cases'" (change)="kind.set('cases')" />
          <span><strong>{{ t('Solved cases') }}</strong><small>{{ t('A problem and what fixed it') }}</small></span>
        </label>
        <label class="choice">
          <input type="radio" name="kind" [checked]="kind() === 'documents'" (change)="kind.set('documents')" />
          <span><strong>{{ t('Documentation') }}</strong><small>{{ t('How something works') }}</small></span>
        </label>
      </fieldset>
      <div class="dropzone" [class.over]="over()" (dragover)="$event.preventDefault(); over.set(true)" (dragleave)="over.set(false)" (drop)="drop($event)">
        <app-icon name="upload" />
        <p>{{ t('Drop files here, or choose them. Accepted: .md, .markdown and .txt') }}</p>
        <div class="actions">
          <label class="button primary">{{ t('Choose files') }}
            <input #files type="file" multiple accept=".md,.markdown,.txt" [disabled]="running()" (change)="choose(files)" />
          </label>
          <label class="button">{{ t('Choose a folder') }}
            <input #folder type="file" webkitdirectory [disabled]="running()" (change)="choose(folder)" />
          </label>
        </div>
      </div>
      @if (total()) {
        <div class="section" role="status">
          <p>{{ t('{0} of {1} files, {2} with errors', results().length, total(), failed().length) }}</p>
          @if (running()) { <progress [max]="total()" [value]="results().length"></progress> }
          @if (failed().length) {
            <ul class="files">
              @for (r of failed(); track r.path) { <li><app-icon name="warning" /><span><code>{{ r.path }}</code> {{ i18n.any(r.error) }}</span></li> }
            </ul>
          }
        </div>
      }
      @if (error()) { <div class="message error" role="alert"><app-icon name="status-error" /><div>{{ i18n.any(error()) }}</div></div> }
      <div class="section">
        <h2>{{ t('Last cases') }}</h2>
        <div class="panel scroll">
          <table>
            <thead><tr><th>{{ t('Title') }}</th><th>{{ t('Stack') }}</th><th>{{ t('Index') }}</th><th class="end-cell"></th></tr></thead>
            <tbody>
              @for (c of cases(); track c.id) {
                <tr>
                  <td>
                    <span class="name"><span class="tile success"><app-icon name="check-mark" /></span>
                      <span><a routerLink="/" [queryParams]="{ case: c.id }">{{ c.title }}</a> <small>{{ c.externalRef }}</small></span></span>
                  </td>
                  <td><span class="lozenges">@for (s of c.stack; track s) { <span class="lozenge">{{ s.toLowerCase() }}</span> }</span></td>
                  <td>
                    @if (c.status === 'INDEXED') { <span class="lozenge success">{{ t('Indexed') }}</span> }
                    @else { <span class="lozenge progress">{{ t('Waiting') }}</span> }
                  </td>
                  <td class="end-cell"><app-confirm [label]="t('Delete')" (confirmed)="remove('cases', c.id)" /></td>
                </tr>
              } @empty { <tr><td colspan="4" class="meta">{{ t('None yet.') }}</td></tr> }
            </tbody>
          </table>
        </div>
      </div>
      <div class="section">
        <h2>{{ t('Last documents') }}</h2>
        <div class="panel scroll">
          <table>
            <thead><tr><th>{{ t('Title') }}</th><th>{{ t('Origin') }}</th><th class="end-cell"></th></tr></thead>
            <tbody>
              @for (d of documents(); track d.id) {
                <tr>
                  <td><span class="name"><span class="tile"><app-icon name="page" /></span><span>{{ d.title }} <small>{{ d.path }}</small></span></span></td>
                  <td>{{ d.repo ?? t('Imported') }}</td>
                  <td class="end-cell">@if (!d.repo) { <app-confirm [label]="t('Delete')" (confirmed)="remove('documents', d.id)" /> }</td>
                </tr>
              } @empty { <tr><td colspan="3" class="meta">{{ t('None yet.') }}</td></tr> }
            </tbody>
          </table>
        </div>
      </div>
    </div>
  `,
})
export class Import {
  protected readonly i18n = inject(I18n);
  protected readonly t = this.i18n.t;
  private readonly api = inject(Api);
  protected readonly kind = signal<Kind>('cases');
  protected readonly over = signal(false);
  protected readonly total = signal(0);
  protected readonly results = signal<Result[]>([]);
  protected readonly failed = computed(() => this.results().filter((r) => r.error));
  protected readonly running = computed(() => this.results().length < this.total());
  protected readonly cases = signal<CaseSummary[]>([]);
  protected readonly documents = signal<DocumentSummary[]>([]);
  protected readonly error = signal('');

  constructor() {
    this.load();
  }

  protected choose(input: HTMLInputElement): void {
    const files = [...(input.files ?? [])];
    input.value = '';
    this.run(files);
  }

  protected drop(event: DragEvent): void {
    event.preventDefault();
    this.over.set(false);
    if (!this.running()) {
      this.run([...(event.dataTransfer?.files ?? [])]);
    }
  }

  private run(chosen: File[]): void {
    const kind = this.kind();
    const files = chosen.filter((f) => /\.(md|markdown|txt)$/i.test(f.name));
    this.results.set([]);
    this.total.set(files.length);
    this.error.set(files.length ? '' : 'No .md, .markdown or .txt file there.');
    from(files).pipe(concatMap((file) => this.send(kind, file))).subscribe({
      next: (r) => this.results.update((all) => [...all, r]),
      complete: () => this.load(),
    });
  }

  protected remove(kind: Kind, id: string): void {
    this.api.remove(kind, id).subscribe({ next: () => this.load(), error: (e) => this.error.set(message(e)) });
  }

  private send(kind: Kind, file: File) {
    const path = file.webkitRelativePath || file.name;
    return this.api.importNotes(kind, path, file).pipe(
      map((saved): Result => ({ path, title: saved.title })),
      catchError((e) => of<Result>({ path, error: message(e) })),
    );
  }

  private load(): void {
    const error = (e: Parameters<typeof message>[0]) => this.error.set(message(e));
    this.api.cases().subscribe({ next: (p) => this.cases.set(p.content), error });
    this.api.documents().subscribe({ next: (p) => this.documents.set(p.content), error });
  }
}
