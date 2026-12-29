import { Component, ElementRef, afterNextRender, input, viewChild } from '@angular/core';

@Component({
  selector: 'app-panel',
  templateUrl: './panel.html',
  styleUrl: './panel.css',
})
export class Panel {
  readonly heading = input.required<string>();
  readonly description = input<string>();
  readonly focusHeading = input(false);

  private readonly title = viewChild.required<ElementRef<HTMLElement>>('title');

  constructor() {
    afterNextRender(() => {
      if (this.focusHeading()) {
        this.title().nativeElement.focus();
      }
    });
  }
}
