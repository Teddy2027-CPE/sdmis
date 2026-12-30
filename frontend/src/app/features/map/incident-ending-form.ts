import { Component, computed, input, output, signal } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import { maxEndingTextLength } from '../../shared/domain/incident/incident.dto';
import { Button } from '../../shared/ui/button/button';
import { FormLayout } from '../../shared/ui/form-layout/form-layout';
import { TextArea } from '../../shared/ui/text-area/text-area';

@Component({
  selector: 'app-incident-ending-form',
  imports: [Button, FormLayout, TextArea, TranslocoPipe],
  templateUrl: './incident-ending-form.html',
})
export class IncidentEndingForm {
  readonly action = input.required<'closure' | 'cancellation'>();
  readonly sending = input(false);
  readonly confirmed = output<string>();
  readonly left = output();

  protected readonly maxTextLength = maxEndingTextLength;
  protected readonly text = signal('');
  protected readonly isTextRequired = computed(() => this.action() === 'cancellation');
  protected readonly isIncomplete = computed(() => this.isTextRequired() && !this.text().trim());

  protected submit(event: Event): void {
    event.preventDefault();
    if (this.isIncomplete() || this.sending()) {
      return;
    }
    this.confirmed.emit(this.text().trim());
  }
}
