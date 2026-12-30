import { CdkMenuTrigger } from '@angular/cdk/menu';
import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { AuthenticationService } from '../../core/auth/authentication.service';
import { LanguageService } from '../../core/language/language.service';
import { supportedLanguages } from '../../core/language/supported-languages';
import { legalNoticePath } from '../../core/navigation/navigation';
import { themeChoices } from '../../core/theme/theme';
import { ThemeService } from '../../core/theme/theme.service';
import { Icon } from '../../shared/ui/icon/icon';
import { Menu, MenuChoice, MenuGroup, MenuItem } from '../../shared/ui/menu/menu';

@Component({
  selector: 'app-account-menu',
  imports: [CdkMenuTrigger, Icon, Menu, MenuChoice, MenuGroup, MenuItem, TranslocoPipe],
  templateUrl: './account-menu.html',
  styleUrl: './account-menu.css',
})
export class AccountMenu {
  protected readonly authentication = inject(AuthenticationService);
  protected readonly language = inject(LanguageService);
  protected readonly supportedLanguages = supportedLanguages;
  protected readonly theme = inject(ThemeService);
  protected readonly themeChoices = themeChoices;
  private readonly router = inject(Router);

  protected async openLegalNotice(): Promise<void> {
    await this.router.navigate(['/', legalNoticePath]);
  }
}
