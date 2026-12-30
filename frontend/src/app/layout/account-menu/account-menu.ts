import {
  CdkMenu,
  CdkMenuGroup,
  CdkMenuItem,
  CdkMenuItemRadio,
  CdkMenuTrigger,
} from '@angular/cdk/menu';
import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { AuthenticationService } from '../../core/auth/authentication.service';
import { LanguageService } from '../../core/language/language.service';
import { supportedLanguages } from '../../core/language/supported-languages';
import { legalNoticePath } from '../../core/navigation/navigation';
import { Icon } from '../../shared/ui/icon/icon';

@Component({
  selector: 'app-account-menu',
  imports: [
    CdkMenu,
    CdkMenuGroup,
    CdkMenuItem,
    CdkMenuItemRadio,
    CdkMenuTrigger,
    Icon,
    TranslocoPipe,
  ],
  templateUrl: './account-menu.html',
  styleUrl: './account-menu.css',
})
export class AccountMenu {
  protected readonly authentication = inject(AuthenticationService);
  protected readonly language = inject(LanguageService);
  protected readonly supportedLanguages = supportedLanguages;
  private readonly router = inject(Router);

  protected async openLegalNotice(): Promise<void> {
    await this.router.navigate(['/', legalNoticePath]);
  }
}
