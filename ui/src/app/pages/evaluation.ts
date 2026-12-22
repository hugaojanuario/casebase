import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';

import { Api, EvalRun, message } from '../api';

@Component({
  selector: 'app-evaluation',
  imports: [DatePipe, DecimalPipe],
  template: `
    <h1>Evaluation runs</h1>
    @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
    @if (runs().length) {
      <div class="scroll">
        <table>
          <thead>
            <tr><th>When</th><th>Dataset</th><th>Variant</th>@for (m of metrics(); track m) { <th>{{ m }}</th> }</tr>
          </thead>
          <tbody>
            @for (r of runs(); track r.id) {
              <tr>
                <td>{{ r.createdAt | date: 'short' }}</td><td>{{ r.datasetVersion }}</td><td>{{ r.config['variant'] }}</td>
                @for (m of metrics(); track m) {
                  <td class="number">{{ r.metrics[m] === undefined ? '' : (r.metrics[m] | number: '1.0-3') }}</td>
                }
              </tr>
            }
          </tbody>
        </table>
      </div>
    } @else {
      <p>No runs saved yet. See eval/README.md.</p>
    }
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
