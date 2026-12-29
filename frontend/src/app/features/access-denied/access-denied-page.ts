import { Component, inject } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import { AuthenticationService } from '../../core/auth/authentication.service';
import { Button } from '../../shared/ui/button/button';
import { Message } from '../../shared/ui/message/message';

@Component({
  selector: 'app-access-denied-page',
  imports: [Button, Message, TranslocoPipe],
  template: `
    <app-message
      [heading]="'accessDenied.title' | transloco"
      [description]="'accessDenied.description' | transloco"
    >
      <button appButton type="button" (click)="authentication.signOut()">
        {{ 'account.signOut' | transloco }}
      </button>
    </app-message>
  `,
})
export class AccessDeniedPage {
  protected readonly authentication = inject(AuthenticationService);
}
