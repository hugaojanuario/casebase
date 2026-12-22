import { DatePipe } from '@angular/common';
import { Component, DestroyRef, inject, signal } from '@angular/core';

import { Api, Repository, message } from '../api';
import { ConfirmButton } from '../confirm-button';
import { Github } from '../github';
import { Icon } from '../icon';
import { I18n } from '../i18n';

const REFRESH = 4000;

@Component({
  selector: 'app-repositories',
  imports: [ConfirmButton, Github, DatePipe, Icon],
  template: `
    <div class="page">
      <div class="page-header">
        <div><h1>{{ t('Repositories') }}</h1><p>{{ t('The server reads the last commit of each one, maps the code and saves its Markdown files. It looks for news every hour.') }}</p></div>
      </div>
      <app-github (added)="load()" />
      <form class="toolbar" (submit)="$event.preventDefault(); add(url, branch)">
        <label class="field grow"><span>{{ t('Address') }}</span><input #url type="url" placeholder="https://github.com/owner/name" required /></label>
        <label class="field short"><span>{{ t('Branch') }}</span><input #branch [placeholder]="t('Default')" /></label>
        <button class="primary"><app-icon name="add" />{{ t('Add repository') }}</button>
      </form>
      @if (error()) { <div class="message error" role="alert"><app-icon name="status-error" /><div>{{ i18n.any(error()) }}</div></div> }
      @if (repositories().length) {
        <div class="panel scroll">
          <table>
            <thead>
              <tr><th>{{ t('Name') }}</th><th>{{ t('Status') }}</th><th class="number">{{ t('Code files') }}</th><th class="number">{{ t('Documents') }}</th><th>{{ t('Updated') }}</th><th class="end-cell"></th></tr>
            </thead>
            <tbody>
              @for (r of repositories(); track r.id) {
                <tr>
                  <td>
                    <span class="name">
                      <span class="tile"><app-icon name="branch" /></span>
                      <span>{{ r.name }} @if (r.branch) { <small>{{ r.branch }}</small> } @if (r.status === 'FAILED') { <small class="field-error">{{ i18n.any(r.error) }}</small> }</span>
                    </span>
                  </td>
                  <td><span class="lozenge" [class]="colors[r.status]">{{ t(labels[r.status]) }}</span></td>
                  <td class="number">{{ r.codeFiles }}</td><td class="number">{{ r.documents }}</td>
                  <td>{{ r.syncedAt ? (r.syncedAt | date: 'short': undefined: i18n.language()) : t('Never') }}</td>
                  <td class="end-cell">
                    <button type="button" class="subtle" [disabled]="busy(r)" (click)="sync(r.id)"><app-icon name="refresh" />{{ t('Update') }}</button>
                    <app-confirm [label]="t('Remove')" (confirmed)="remove(r.id)" />
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      } @else {
        <div class="empty"><app-icon name="branch" /><h2>{{ t('No repository yet') }}</h2><p>{{ t('Add the address of one to give the assistants a map of its code.') }}</p></div>
      }
    </div>
  `,
})
export class Repositories {
  protected readonly i18n = inject(I18n);
  protected readonly t = this.i18n.t;
  private readonly api = inject(Api);
  protected readonly labels = { QUEUED: 'Waiting', SYNCING: 'Reading', READY: 'Ready', FAILED: 'Failed' } as const;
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

  protected load(): void {
    this.api.repositories().subscribe({
      next: (p) => this.repositories.set(p.content),
      error: (e) => this.error.set(message(e)),
    });
  }
}
