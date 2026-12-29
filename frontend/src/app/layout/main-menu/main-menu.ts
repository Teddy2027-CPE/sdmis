import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { AuthenticationService } from '../../core/auth/authentication.service';
import { navigationEntries } from '../../core/navigation/navigation';
import { Icon } from '../../shared/ui/icon/icon';
import { AccountMenu } from '../account-menu/account-menu';
import { Clock } from '../clock/clock';

@Component({
  selector: 'app-main-menu',
  imports: [AccountMenu, Clock, Icon, RouterLink, RouterLinkActive, TranslocoPipe],
  templateUrl: './main-menu.html',
  styleUrl: './main-menu.css',
})
export class MainMenu {
  private readonly authentication = inject(AuthenticationService);

  protected readonly entries = computed(() =>
    navigationEntries.filter((entry) => this.authentication.hasAnyRole(entry.roles)),
  );
}
