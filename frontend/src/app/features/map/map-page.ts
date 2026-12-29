import { Component } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import { CityMap } from '../../shared/domain/map/city-map';
import { Panel } from '../../shared/ui/panel/panel';
import { SplitLayout } from '../../shared/ui/split-layout/split-layout';

@Component({
  selector: 'app-map-page',
  imports: [CityMap, Panel, SplitLayout, TranslocoPipe],
  templateUrl: './map-page.html',
})
export class MapPage {}
