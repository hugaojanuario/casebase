import { Component, computed, inject, input } from '@angular/core';

import { Photo } from './photo';

/** The person who is logged in: the photo, or the initials without one. */
@Component({
  selector: 'app-avatar',
  template: `
    @if (photo.url(); as url) { <img class="avatar" [src]="url" alt="" /> }
    @else { <span class="avatar" aria-hidden="true">{{ initials() }}</span> }
  `,
})
export class Avatar {
  readonly name = input.required<string>();
  protected readonly photo = inject(Photo);
  protected readonly initials = computed(() =>
    this.name().trim().split(/\s+/).slice(0, 2).map((word) => word.charAt(0).toUpperCase()).join(''));
}
