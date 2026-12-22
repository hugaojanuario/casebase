import { Component, inject, signal } from '@angular/core';

import { Api, Module, message } from '../api';
import { Icon } from '../icon';
import { I18n } from '../i18n';

const list = (text: string, separator: RegExp) => text.split(separator).map((s) => s.trim()).filter(Boolean);

@Component({
  selector: 'app-modules',
  imports: [Icon],
  template: `
    <div class="page">
      <div class="page-header">
        <div><h1>{{ t('Modules') }}</h1><p>{{ t('What the assistant reads about a module before working on it. Saving an existing one replaces its description.') }}</p></div>
        @if (!form()) { <button type="button" class="primary" (click)="edit(null)"><app-icon name="add" />{{ t('Create module') }}</button> }
      </div>
      @if (error()) { <div class="message error" role="alert"><app-icon name="status-error" /><div>{{ i18n.any(error()) }}</div></div> }
      @if (form(); as f) {
        <form class="card form-grid" (submit)="$event.preventDefault(); save(system, name, stack, paths, description)">
          <h2 class="full">{{ f.module ? t('Edit {0}', f.module.name) : t('New module') }}</h2>
          <label class="field"><span>{{ t('System') }} <em>*</em></span><input #system placeholder="billing" maxlength="120" required [value]="f.module?.system ?? ''" /></label>
          <label class="field"><span>{{ t('Module') }} <em>*</em></span><input #name placeholder="invoice-export" maxlength="120" required [value]="f.module?.name ?? ''" /></label>
          <label class="field"><span>{{ t('Stack, separated by commas') }}</span><input #stack placeholder="java, oracle" [value]="f.module?.stack?.join(', ') ?? ''" /></label>
          <label class="field full"><span>{{ t('Source paths, one per line') }}</span><textarea #paths rows="2" [value]="f.module?.paths?.join('\\n') ?? ''"></textarea></label>
          <label class="field full"><span>{{ t('What it does, business rules, who uses it') }}</span><textarea #description rows="6" [value]="f.module?.description ?? ''"></textarea></label>
          <div class="actions full"><button class="primary">{{ t('Save') }}</button><button type="button" class="subtle" (click)="form.set(null)">{{ t('Cancel') }}</button></div>
        </form>
      }
      @if (modules().length) {
        <div class="modules">
          @for (m of modules(); track m.id) {
            <article class="card">
              <header>
                <span class="tile"><app-icon name="component" /></span>
                <div><h3>{{ m.name }}</h3><span class="meta">{{ m.system }}</span></div>
                <button type="button" class="subtle icon" [attr.aria-label]="t('Edit {0}', m.name)" (click)="edit(m)"><app-icon name="edit" /></button>
              </header>
              @if (m.description) { <p>{{ m.description }}</p> }
              <span class="lozenges">@for (s of m.stack; track s) { <span class="lozenge">{{ s.toLowerCase() }}</span> }</span>
            </article>
          }
        </div>
      } @else if (!form()) {
        <div class="empty"><app-icon name="component" /><h2>{{ t('No module yet') }}</h2><p>{{ t('Describe the ones that receive most tickets first.') }}</p></div>
      }
    </div>
  `,
})
export class Modules {
  protected readonly i18n = inject(I18n);
  protected readonly t = this.i18n.t;
  private readonly api = inject(Api);
  protected readonly modules = signal<Module[]>([]);
  /** Open while there is a value; without a module it creates one. */
  protected readonly form = signal<{ module: Module | null } | null>(null);
  protected readonly error = signal('');

  constructor() {
    this.load();
  }

  protected edit(module: Module | null): void {
    this.form.set({ module });
    scrollTo({ top: 0 });
  }

  protected save(...[system, name, stack, paths, description]: (HTMLInputElement | HTMLTextAreaElement)[]): void {
    this.error.set('');
    this.api.saveModule({
      system: system.value, name: name.value, stack: list(stack.value, /,/), paths: list(paths.value, /\n/),
      description: description.value,
    }).subscribe({
      next: () => {
        this.form.set(null);
        this.load();
      },
      error: (e) => this.error.set(message(e)),
    });
  }

  private load(): void {
    this.api.modules().subscribe({ next: (p) => this.modules.set(p.content), error: (e) => this.error.set(message(e)) });
  }
}
