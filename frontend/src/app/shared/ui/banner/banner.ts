import { Component, input } from '@angular/core';
import { Icon } from '../icon/icon';
import { IconName } from '../icon/icons';

@Component({
  selector: 'app-banner',
  imports: [Icon],
  templateUrl: './banner.html',
  styleUrl: './banner.css',
  host: { role: 'status' },
})
export class Banner {
  readonly icon = input.required<IconName>();
  readonly heading = input.required<string>();
  readonly description = input.required<string>();
}
