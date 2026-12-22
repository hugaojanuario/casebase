import { DatePipe } from '@angular/common';
import { Component, DestroyRef, inject, signal } from '@angular/core';

import { Api, Repository, message } from '../api';
import { ConfirmButton } from '../confirm-button';
import { Icon } from '../icon';

const REFRESH = 4000;

@Component({
  selector: 'app-repositories',
  imports: [ConfirmButton, DatePipe, Icon],
  template: `
    <div class="page">
      <div class="page-header">
        <div><h1>Repositories</h1><p>The server reads the last commit of each one, maps the code and saves its Markdown files. It looks for news every hour.</p></div>
      </div>
      <form class="toolbar" (submit)="$event.preventDefault(); add(url, branch)">
        <label class="field grow"><span>Address</span><input #url type="url" placeholder="https://github.com/owner/name" required /></label>
        <label class="field short"><span>Branch</span><input #branch placeholder="Default" /></label>
        <button class="primary"><app-icon name="add" />Add repository</button>
      </form>
      @if (error()) { <div class="message error" role="alert"><app-icon name="status-error" /><div>{{ error() }}</div></div> }
      @if (repositories().length) {
        <div class="panel scroll">
          <table>
            <thead>
              <tr><th>Name</th><th>Status</th><th class="number">Code files</th><th class="number">Documents</th><th>Updated</th><th class="end-cell"></th></tr>
            </thead>
            <tbody>
              @for (r of repositories(); track r.id) {
                <tr>
                  <td>
                    <span class="name">
                      <span class="tile"><app-icon name="branch" /></span>
                      <span>{{ r.name }} @if (r.branch) { <small>{{ r.branch }}</small> } @if (r.status === 'FAILED') { <small class="field-error">{{ r.error }}</small> }</span>
                    </span>
                  </td>
                  <td><span class="lozenge" [class]="colors[r.status]">{{ labels[r.status] }}</span></td>
                  <td class="number">{{ r.codeFiles }}</td><td class="number">{{ r.documents }}</td>
                  <td>{{ r.syncedAt ? (r.syncedAt | date: 'short') : 'Never' }}</td>
                  <td class="end-cell">
                    <button type="button" class="subtle" [disabled]="busy(r)" (click)="sync(r.id)"><app-icon name="refresh" />Update</button>
                    <app-confirm label="Remove" (confirmed)="remove(r.id)" />
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      } @else {
        <div class="empty"><app-icon name="branch" /><h2>No repository yet</h2><p>Add the address of one to give the assistants a map of its code.</p></div>
      }
    </div>
  `,
})
export class Repositories {
  private readonly api = inject(Api);
  protected readonly labels = { QUEUED: 'Waiting', SYNCING: 'Reading', READY: 'Ready', FAILED: 'Failed' };
  protected readonly colors = { QUEUED: '', SYNCING: 'progress', READY: 'success', FAILED: 'danger' };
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
