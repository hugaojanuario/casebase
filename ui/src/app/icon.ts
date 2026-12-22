import { Component, computed, input } from '@angular/core';

import { ICONS, IconName } from './icons';

@Component({
  selector: 'app-icon',
  template: `
    <svg viewBox="0 0 16 16" width="16" height="16" fill="currentColor" aria-hidden="true">
      <path fill-rule="evenodd" clip-rule="evenodd" [attr.d]="path()" />
    </svg>
  `,
})
export class Icon {
  readonly name = input.required<IconName>();
  protected readonly path = computed(() => ICONS[this.name()]);
}
