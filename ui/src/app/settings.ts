import { Component, ElementRef, inject, input, signal, viewChild } from '@angular/core';

import { Caller, message } from './api';
import { Avatar } from './avatar';
import { I18n, LANGUAGES, Language } from './i18n';
import { Icon } from './icon';
import { IconName } from './icons';
import { Photo, square } from './photo';
import { Text } from './texts';
import { Theme } from './theme';

export type Tab = 'profile' | 'language' | 'appearance';

const TABS: { id: Tab; label: Text; icon: IconName }[] = [
  { id: 'profile', label: 'Profile', icon: 'person' },
  { id: 'language', label: 'Language', icon: 'globe' },
  { id: 'appearance', label: 'Appearance', icon: 'theme' },
];

@Component({
  selector: 'app-settings',
  imports: [Avatar, Icon],
  template: `
    <dialog #dialog class="settings" aria-labelledby="settings-title" (click)="$event.target === dialog && dialog.close()">
      <div class="settings-body">
        <header>
          <h2 id="settings-title">{{ t('Settings') }}</h2>
          <button type="button" class="subtle icon" [attr.aria-label]="t('Close')" (click)="dialog.close()"><app-icon name="cross" /></button>
        </header>
        <nav>
          @for (item of tabs; track item.id) {
            <button type="button" class="subtle" [attr.aria-current]="tab() === item.id ? 'page' : null" (click)="tab.set(item.id)">
              <app-icon [name]="item.icon" />{{ t(item.label) }}
            </button>
          }
        </nav>
        <section>
          @switch (tab()) {
            @case ('profile') {
              <h3>{{ t('Profile photo') }}</h3>
              <div class="photo">
                <app-avatar [name]="caller().name" />
                <div class="actions">
                  <label class="button primary">{{ t('Change photo') }}
                    <input #file type="file" accept="image/*" [disabled]="saving()" (change)="change(file)" />
                  </label>
                  @if (photo.url()) { <button type="button" [disabled]="saving()" (click)="remove()">{{ t('Remove photo') }}</button> }
                </div>
              </div>
              @if (error()) { <p class="field-error" role="alert"><app-icon name="status-error" />{{ i18n.any(error()) }}</p> }
              <p class="hint">{{ t('It is saved on the server, and appears wherever you log in with your key.') }}</p>
              <div class="field"><span>{{ t('Name') }}</span>{{ caller().name }}</div>
              <div class="field"><span>{{ t('Access') }}</span>{{ t(caller().admin ? 'Administrator' : 'Personal key') }}</div>
            }
            @case ('language') {
              <label class="field">
                <span>{{ t('Language of the panel') }}</span>
                <select #language (change)="i18n.choose(language.value)">
                  <option value="" [selected]="!i18n.chosen()">{{ t('Automatic, now {0}', languages[i18n.browser()]) }}</option>
                  @for (l of codes; track l) { <option [value]="l" [lang]="l" [selected]="i18n.chosen() === l">{{ languages[l] }}</option> }
                </select>
              </label>
              <p class="hint">{{ t('The automatic option follows the language of your browser.') }}</p>
            }
            @case ('appearance') {
              <h3>{{ t('Theme') }}</h3>
              <div class="actions">
                <button type="button" [attr.aria-pressed]="theme.dark()" (click)="theme.use(true)">{{ t('Dark') }}</button>
                <button type="button" [attr.aria-pressed]="!theme.dark()" (click)="theme.use(false)">{{ t('Light') }}</button>
              </div>
            }
          }
        </section>
      </div>
    </dialog>
  `,
})
export class Settings {
  readonly caller = input.required<Caller>();
  protected readonly tabs = TABS;
  protected readonly languages = LANGUAGES;
  protected readonly codes = Object.keys(LANGUAGES) as Language[];
  protected readonly i18n = inject(I18n);
  protected readonly t = this.i18n.t;
  protected readonly photo = inject(Photo);
  protected readonly theme = inject(Theme);
  protected readonly tab = signal<Tab>('profile');
  protected readonly saving = signal(false);
  protected readonly error = signal('');
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  open(tab: Tab): void {
    this.tab.set(tab);
    this.error.set('');
    this.dialog().nativeElement.showModal();
  }

  protected async change(input: HTMLInputElement): Promise<void> {
    const file = input.files?.[0];
    input.value = '';
    if (!file) {
      return;
    }
    this.error.set('');
    try {
      this.send(this.photo.save(await square(file)));
    } catch {
      this.error.set('This file is not an image that the browser can open.');
    }
  }

  protected remove(): void {
    this.error.set('');
    this.send(this.photo.remove());
  }

  private send(request: ReturnType<Photo['save']>): void {
    this.saving.set(true);
    request.subscribe({
      next: () => this.saving.set(false),
      error: (e) => { this.error.set(message(e)); this.saving.set(false); },
    });
  }
}
