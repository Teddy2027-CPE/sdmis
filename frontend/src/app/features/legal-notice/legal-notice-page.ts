import { Component } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import { mapSources } from '../../shared/domain/map/map-sources';
import { Page } from '../../shared/ui/page/page';
import { Table } from '../../shared/ui/table/table';

@Component({
  selector: 'app-legal-notice-page',
  imports: [Page, Table, TranslocoPipe],
  templateUrl: './legal-notice-page.html',
})
export class LegalNoticePage {
  protected readonly mapSources = mapSources;
}
