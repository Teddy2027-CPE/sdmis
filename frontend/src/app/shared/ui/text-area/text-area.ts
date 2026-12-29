import { Component, input, model } from '@angular/core';

@Component({
  selector: 'app-text-area',
  templateUrl: './text-area.html',
  styleUrl: './text-area.css',
})
export class TextArea {
  readonly label = input.required<string>();
  readonly note = input<string>();
  readonly maxLength = input.required<number>();
  readonly value = model('');

  protected update(event: Event): void {
    if (event.target instanceof HTMLTextAreaElement) {
      this.value.set(event.target.value);
    }
  }
}
