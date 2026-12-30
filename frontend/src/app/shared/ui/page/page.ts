import { Component, input } from '@angular/core';

@Component({
  selector: 'app-page',
  template: `
    <h1>{{ heading() }}</h1>
    <ng-content />
  `,
  styleUrl: './page.css',
})
export class Page {
  readonly heading = input.required<string>();
}
