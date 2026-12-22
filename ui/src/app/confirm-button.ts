import { Component, input, output, signal } from '@angular/core';

/** Asks again on the button itself: the first click only arms it. */
@Component({
  selector: 'app-confirm',
  template: `
    <button type="button" [class.subtle]="!armed()" [class.danger]="armed()" (click)="click()" (blur)="armed.set(false)">
      {{ armed() ? 'Click again to confirm' : label() }}
    </button>
  `,
})
export class ConfirmButton {
  readonly label = input.required<string>();
  readonly confirmed = output<void>();
  protected readonly armed = signal(false);

  protected click(): void {
    if (this.armed()) {
      this.confirmed.emit();
    }
    this.armed.update((armed) => !armed);
  }
}
