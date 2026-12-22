import { registerLocaleData } from '@angular/common';
import es from '@angular/common/locales/es';
import pt from '@angular/common/locales/pt';
import { Injectable, computed, effect, signal } from '@angular/core';

import { TEXTS, Text } from './texts';

registerLocaleData(pt);
registerLocaleData(es);

const STORAGE = 'casebase-language';

export const LANGUAGES = { pt: 'Português (Brasil)', en: 'English', es: 'Español' } as const;
export type Language = keyof typeof LANGUAGES;

const isLanguage = (value: string | null): value is Language => value !== null && Object.hasOwn(LANGUAGES, value);

const ofBrowser = (): Language => navigator.languages.map((tag) => tag.slice(0, 2).toLowerCase()).find(isLanguage) ?? 'en';

/** Answers of the server that carry values, such as "Repository already registered: {0}". */
const PATTERNS = (Object.keys(TEXTS.pt) as Text[]).filter((text) => text.includes('{0}')).map((text) => ({
  text, pattern: new RegExp(`^${text.replace(/[.*+?^$()|[\]\\]/g, '\\$&').replace(/\{\d\}/g, '(.+?)')}$`),
}));

/** Follows the browser until the person chooses a language. */
@Injectable({ providedIn: 'root' })
export class I18n {
  readonly chosen = signal<Language | null>(this.saved());
  readonly browser = signal(ofBrowser());
  readonly language = computed(() => this.chosen() ?? this.browser());

  constructor() {
    addEventListener('languagechange', () => this.browser.set(ofBrowser()));
    effect(() => (document.documentElement.lang = this.language() === 'pt' ? 'pt-BR' : this.language()));
  }

  choose(value: string): void {
    const language = isLanguage(value) ? value : null;
    this.chosen.set(language);
    if (language) {
      localStorage.setItem(STORAGE, language);
    } else {
      localStorage.removeItem(STORAGE);
    }
  }

  readonly t = (text: Text, ...values: (string | number | null)[]): string => {
    const language = this.language();
    const translated: string = language === 'en' ? text : TEXTS[language][text];
    return translated.replace(/\{(\d)\}/g, (_, i) => String(values[+i] ?? ''));
  };

  /** For what comes from the server: a text without translation stays as it is. */
  readonly any = (text: string | undefined | null): string => {
    if (!text) {
      return '';
    }
    if (Object.hasOwn(TEXTS.pt, text)) {
      return this.t(text as Text);
    }
    for (const known of PATTERNS) {
      const found = known.pattern.exec(text);
      if (found) {
        return this.t(known.text, ...found.slice(1));
      }
    }
    return text;
  };

  private saved(): Language | null {
    const value = localStorage.getItem(STORAGE);
    return isLanguage(value) ? value : null;
  }
}
