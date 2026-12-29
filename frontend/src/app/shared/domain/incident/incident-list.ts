import { Component, inject, input } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import { LanguageService } from '../../../core/language/language.service';
import { formatParisTime } from '../../date/paris-time';
import { IncidentMarker } from './incident-marker';
import type { Incident } from './incident.dto';

@Component({
  selector: 'app-incident-list',
  imports: [IncidentMarker, TranslocoPipe],
  templateUrl: './incident-list.html',
  styleUrl: './incident-list.css',
})
export class IncidentList {
  readonly heading = input.required<string>();
  readonly incidents = input.required<readonly Incident[]>();

  private readonly language = inject(LanguageService);

  protected formatTime(reportedAt: string): string {
    return formatParisTime(new Date(reportedAt), this.language.current());
  }
}
