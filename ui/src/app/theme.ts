import { Injectable, effect, signal } from '@angular/core';

const STORAGE = 'casebase-theme';

/** Dark until the person chooses. */
@Injectable({ providedIn: 'root' })
export class Theme {
  readonly dark = signal(localStorage.getItem(STORAGE) !== 'light');

  constructor() {
    effect(() => (document.documentElement.style.colorScheme = this.dark() ? 'dark' : 'light'));
  }

  toggle(): void {
    this.dark.update((dark) => !dark);
    localStorage.setItem(STORAGE, this.dark() ? 'dark' : 'light');
  }
}
