import { Component, input } from '@angular/core';
import { Icon } from '../icon/icon';

@Component({
  selector: 'app-notice',
  imports: [Icon],
  templateUrl: './notice.html',
  styleUrl: './notice.css',
})
export class Notice {
  readonly heading = input.required<string>();
  readonly description = input<string>();
  readonly tone = input<'warning' | 'success'>('warning');
}
