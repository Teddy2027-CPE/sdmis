import { Component, input } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import { Message } from '../../shared/ui/message/message';

@Component({
  selector: 'app-upcoming-page',
  imports: [Message, TranslocoPipe],
  template: `
    <app-message
      [heading]="titleKey() | transloco"
      [description]="'upcomingPage.description' | transloco"
    />
  `,
})
export class UpcomingPage {
  readonly titleKey = input.required<string>();
}
