import { Component, input } from '@angular/core';

@Component({
  selector: 'app-message',
  templateUrl: './message.html',
  styleUrl: './message.css',
})
export class Message {
  readonly heading = input.required<string>();
  readonly description = input.required<string>();
}
