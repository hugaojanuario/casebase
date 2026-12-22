import { DatePipe } from '@angular/common';
import { Component, DestroyRef, inject, signal } from '@angular/core';

import { Api, Repository, message } from '../api';
import { ConfirmButton } from '../confirm-button';

const REFRESH = 4000;

@Component({
  selector: 'app-repositories',
  imports: [ConfirmButton, DatePipe],
  template: `
    <h1>Repositories</h1>
    <p>The server reads the last commit of each one, maps the code and saves its Markdown files. It looks for news every hour.</p>
    <form (submit)="$event.preventDefault(); add(url, branch)">
      <input #url type="url" aria-label="Address" placeholder="https://github.com/owner/name" required />
      <input #branch class="short" aria-label="Branch" placeholder="Branch (default)" />
      <button>Add</button>
    </form>
    @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
    @for (r of repositories(); track r.id) {
      <article>
        <h2>{{ r.name }} @if (r.branch) { <small>{{ r.branch }}</small> }</h2>
        <p class="meta">
          {{ labels[r.status] }} · {{ r.codeFiles }} code files · {{ r.documents }} documents
          @if (r.syncedAt) { · updated {{ r.syncedAt | date: 'short' }} }
        </p>
        @if (r.status === 'FAILED') { <p class="error">{{ r.error }}</p> }
        <p class="actions">
          <button type="button" [disabled]="busy(r)" (click)="sync(r.id)">Update now</button>
          <app-confirm label="Remove" (confirmed)="remove(r.id)" />
        </p>
      </article>
    } @empty {
      <p>No repository yet.</p>
    }
  `,
})
export class Repositories {
  private readonly api = inject(Api);
  protected readonly labels = { QUEUED: 'Waiting', SYNCING: 'Reading and indexing…', READY: 'Ready', FAILED: 'Failed' };
  protected readonly repositories = signal<Repository[]>([]);
  protected readonly error = signal('');

  constructor() {
    this.load();
    const timer = setInterval(() => this.repositories().some((r) => this.busy(r)) && this.load(), REFRESH);
    inject(DestroyRef).onDestroy(() => clearInterval(timer));
  }

  protected busy(r: Repository): boolean {
    return r.status === 'QUEUED' || r.status === 'SYNCING';
  }

  protected add(url: HTMLInputElement, branch: HTMLInputElement): void {
    this.error.set('');
    this.api.addRepository(url.value, branch.value).subscribe({
      next: () => { url.value = branch.value = ''; this.load(); },
      error: (e) => this.error.set(message(e)),
    });
  }

  protected sync(id: string): void {
    this.api.syncRepository(id).subscribe({ next: () => this.load(), error: (e) => this.error.set(message(e)) });
  }

  protected remove(id: string): void {
    this.api.removeRepository(id).subscribe({ next: () => this.load(), error: (e) => this.error.set(message(e)) });
  }

  private load(): void {
    this.api.repositories().subscribe({
      next: (p) => this.repositories.set(p.content),
      error: (e) => this.error.set(message(e)),
    });
  }
}
