import { Component, DOCUMENT, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { AuthenticationService } from './core/auth/authentication.service';
import { Button } from './shared/ui/button/button';
import { Message } from './shared/ui/message/message';

@Component({
  selector: 'app-root',
  imports: [Button, Message, RouterOutlet, TranslocoPipe],
  templateUrl: './app.html',
})
export class App {
  private readonly document = inject(DOCUMENT);
  protected readonly authentication = inject(AuthenticationService);

  protected retry(): void {
    this.document.location.assign(this.document.baseURI);
  }
}
