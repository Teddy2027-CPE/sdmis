import { Component, inject } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import { AuthenticationService } from '../../core/auth/authentication.service';
import { mapSources } from '../../shared/domain/map/map-sources';
import { Button } from '../../shared/ui/button/button';
import { Page } from '../../shared/ui/page/page';
import { Table } from '../../shared/ui/table/table';

@Component({
  selector: 'app-legal-notice-page',
  imports: [Button, Page, Table, TranslocoPipe],
  templateUrl: './legal-notice-page.html',
})
export class LegalNoticePage {
  protected readonly authentication = inject(AuthenticationService);
  protected readonly contactAddress = 'christopherbondier@gmail.com';
  protected readonly complaintAddress = 'https://www.cnil.fr/fr/plaintes';
  protected readonly mapSources = mapSources;
}
