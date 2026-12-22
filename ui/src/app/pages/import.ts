import { Component, computed, inject, signal } from '@angular/core';
import { catchError, concatMap, from, map, of } from 'rxjs';

import { Api, CaseSummary, DocumentSummary, message } from '../api';
import { ConfirmButton } from '../confirm-button';

interface Result {
  path: string;
  title?: string;
  error?: string;
}

type Kind = 'cases' | 'documents';

@Component({
  selector: 'app-import',
  imports: [ConfirmButton],
  template: `
    <h1>Import Markdown</h1>
    <p>
      <strong>Solved cases</strong> tell a problem and what fixed it. <strong>Documentation</strong> explains how something
      works. Any format is accepted, and headings such as Problema, Causa and Solução improve the result. Importing the same
      path again updates it.
    </p>
    <form (submit)="$event.preventDefault()">
      <select #kind aria-label="What the files are">
        <option value="cases">Solved cases</option>
        <option value="documents">Documentation</option>
      </select>
      <label class="file">Choose files
        <input #files type="file" multiple accept=".md,.markdown,.txt" [disabled]="running()" (change)="run(kind.value, files)" />
      </label>
      <label class="file">Choose a folder
        <input #folder type="file" webkitdirectory [disabled]="running()" (change)="run(kind.value, folder)" />
      </label>
    </form>
    @if (total()) {
      <p role="status">
        {{ results().length }} of {{ total() }} files, {{ failed().length }} with errors
        @if (running()) { <progress [max]="total()" [value]="results().length"></progress> }
      </p>
      <ul>@for (r of failed(); track r.path) { <li><code>{{ r.path }}</code>: <span class="error">{{ r.error }}</span></li> }</ul>
    }
    @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
    <h2>Last cases</h2>
    <ul class="rows">
      @for (c of cases(); track c.id) {
        <li>
          <span>{{ c.title }} <small>{{ c.externalRef }} · {{ c.status === 'INDEXED' ? 'indexed' : 'waiting' }}</small></span>
          <app-confirm label="Delete" (confirmed)="remove('cases', c.id)" />
        </li>
      } @empty { <li>None yet.</li> }
    </ul>
    <h2>Last documents</h2>
    <ul class="rows">
      @for (d of documents(); track d.id) {
        <li>
          <span>{{ d.title }} <small>{{ d.repo ? d.repo + '/' : '' }}{{ d.path }}</small></span>
          @if (!d.repo) { <app-confirm label="Delete" (confirmed)="remove('documents', d.id)" /> }
        </li>
      } @empty { <li>None yet.</li> }
    </ul>
  `,
})
export class Import {
  private readonly api = inject(Api);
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

  protected run(kind: string, input: HTMLInputElement): void {
    const files = [...(input.files ?? [])].filter((f) => /\.(md|markdown|txt)$/i.test(f.name));
    input.value = '';
    this.results.set([]);
    this.total.set(files.length);
    this.error.set(files.length ? '' : 'No .md, .markdown or .txt file there.');
    from(files).pipe(concatMap((file) => this.send(kind as Kind, file))).subscribe({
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
