import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';

import { Api, EvalRun, message } from '../api';
import { Icon } from '../icon';

@Component({
  selector: 'app-evaluation',
  imports: [DatePipe, DecimalPipe, Icon],
  template: `
    <div class="page">
      <div class="page-header"><div><h1>Evaluation</h1><p>How well search and triage did in each measured run.</p></div></div>
      @if (error()) { <div class="message error" role="alert"><app-icon name="status-error" /><div>{{ error() }}</div></div> }
      @if (runs().length) {
        <div class="panel scroll">
          <table>
            <thead>
              <tr><th>When</th><th>Dataset</th><th>Variant</th>@for (m of metrics(); track m) { <th class="number">{{ m }}</th> }</tr>
            </thead>
            <tbody>
              @for (r of runs(); track r.id) {
                <tr>
                  <td>{{ r.createdAt | date: 'short' }}</td><td>{{ r.datasetVersion }}</td>
                  <td>@if (r.config['variant']) { <span class="lozenge">{{ r.config['variant'] }}</span> }</td>
                  @for (m of metrics(); track m) {
                    <td class="number">{{ r.metrics[m] === undefined ? '' : (r.metrics[m] | number: '1.0-3') }}</td>
                  }
                </tr>
              }
            </tbody>
          </table>
        </div>
      } @else if (!error()) {
        <div class="empty"><app-icon name="chart-bar" /><h2>No run saved yet</h2><p>See <code>eval/README.md</code>.</p></div>
      }
    </div>
  `,
})
export class Evaluation {
  protected readonly runs = signal<EvalRun[]>([]);
  protected readonly error = signal('');
  protected readonly metrics = computed(() => [...new Set(this.runs().flatMap((r) => Object.keys(r.metrics)))].sort());

  constructor() {
    inject(Api).evalRuns().subscribe({ next: (p) => this.runs.set(p.content), error: (e) => this.error.set(message(e)) });
  }
}
