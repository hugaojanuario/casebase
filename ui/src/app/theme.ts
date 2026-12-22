import { Injectable, effect, signal } from '@angular/core';

const STORAGE = 'casebase-theme';

/** Dark until the person chooses. */
@Injectable({ providedIn: 'root' })
export class Theme {
  readonly dark = signal(localStorage.getItem(STORAGE) !== 'light');

  constructor() {
    effect(() => (document.documentElement.style.colorScheme = this.dark() ? 'dark' : 'light'));
  }

  use(dark: boolean): void {
    this.dark.set(dark);
    localStorage.setItem(STORAGE, dark ? 'dark' : 'light');
  }
}
