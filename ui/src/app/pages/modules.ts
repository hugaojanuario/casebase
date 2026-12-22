import { Component, inject, signal } from '@angular/core';

import { Api, Module, message } from '../api';

const list = (text: string, separator: RegExp) => text.split(separator).map((s) => s.trim()).filter(Boolean);

@Component({
  selector: 'app-modules',
  template: `
    <h1>Systems and modules</h1>
    <p>What the assistant reads about a module before working on it. Saving an existing one replaces its description.</p>
    <form class="column" (submit)="$event.preventDefault(); save(system, name, stack, paths, description)">
      <input #system aria-label="System" placeholder="System, for example billing" maxlength="120" required
        [value]="editing()?.system ?? ''" />
      <input #name aria-label="Module" placeholder="Module, for example invoice-export" maxlength="120" required
        [value]="editing()?.name ?? ''" />
      <input #stack aria-label="Stack" placeholder="Stack, separated by commas: java, oracle"
        [value]="editing()?.stack?.join(', ') ?? ''" />
      <textarea #paths rows="2" aria-label="Paths" placeholder="Source paths, one per line"
        [value]="editing()?.paths?.join('\n') ?? ''"></textarea>
      <textarea #description rows="6" aria-label="Description" placeholder="What it does, business rules, who uses it"
        [value]="editing()?.description ?? ''"></textarea>
      <button>Save</button>
    </form>
    @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
    @for (m of modules(); track m.id) {
      <article>
        <h2><button class="link" (click)="editing.set(m)">{{ m.system }} / {{ m.name }}</button></h2>
        <p class="meta">{{ m.stack.join(', ') }}</p>
        <p>{{ m.description }}</p>
      </article>
    }
  `,
})
export class Modules {
  private readonly api = inject(Api);
  protected readonly modules = signal<Module[]>([]);
  protected readonly editing = signal<Module | null>(null);
  protected readonly error = signal('');

  constructor() {
    this.load();
  }

  protected save(...[system, name, stack, paths, description]: (HTMLInputElement | HTMLTextAreaElement)[]): void {
    this.error.set('');
    this.api.saveModule({
      system: system.value, name: name.value, stack: list(stack.value, /,/), paths: list(paths.value, /\n/),
      description: description.value,
    }).subscribe({
      next: () => {
        this.editing.set(null);
        [system, name, stack, paths, description].forEach((field) => (field.value = ''));
        this.load();
      },
      error: (e) => this.error.set(message(e)),
    });
  }

  private load(): void {
    this.api.modules().subscribe({ next: (p) => this.modules.set(p.content), error: (e) => this.error.set(message(e)) });
  }
}
