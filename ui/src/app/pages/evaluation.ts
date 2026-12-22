import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';

import { Api, EvalRun, message } from '../api';
import { Icon } from '../icon';
import { I18n } from '../i18n';

@Component({
  selector: 'app-evaluation',
  imports: [DatePipe, DecimalPipe, Icon],
  template: `
    <div class="page">
      <div class="page-header"><div><h1>{{ t('Evaluation') }}</h1><p>{{ t('How well search and triage did in each measured run.') }}</p></div></div>
      @if (error()) { <div class="message error" role="alert"><app-icon name="status-error" /><div>{{ i18n.any(error()) }}</div></div> }
      @if (runs().length) {
        <div class="panel scroll">
          <table>
            <thead>
              <tr><th>{{ t('When') }}</th><th>{{ t('Dataset') }}</th><th>{{ t('Variant') }}</th>@for (m of metrics(); track m) { <th class="number">{{ m }}</th> }</tr>
            </thead>
            <tbody>
              @for (r of runs(); track r.id) {
                <tr>
                  <td>{{ r.createdAt | date: 'short': undefined: i18n.language() }}</td><td>{{ r.datasetVersion }}</td>
                  <td>@if (r.config['variant']) { <span class="lozenge">{{ r.config['variant'] }}</span> }</td>
                  @for (m of metrics(); track m) {
                    <td class="number">{{ r.metrics[m] === undefined ? '' : (r.metrics[m] | number: '1.0-3': i18n.language()) }}</td>
                  }
                </tr>
              }
            </tbody>
          </table>
        </div>
      } @else if (!error()) {
        <div class="empty"><app-icon name="chart-bar" /><h2>{{ t('No run saved yet') }}</h2><p>{{ t('See {0}.', 'eval/README.md') }}</p></div>
      }
    </div>
  `,
})
export class Evaluation {
  protected readonly i18n = inject(I18n);
  protected readonly t = this.i18n.t;
  protected readonly runs = signal<EvalRun[]>([]);
  protected readonly error = signal('');
  protected readonly metrics = computed(() => [...new Set(this.runs().flatMap((r) => Object.keys(r.metrics)))].sort());

  constructor() {
    inject(Api).evalRuns().subscribe({ next: (p) => this.runs.set(p.content), error: (e) => this.error.set(message(e)) });
  }
}
