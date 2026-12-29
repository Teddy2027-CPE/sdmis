import { Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { map, timer } from 'rxjs';
import { LanguageService } from '../../core/language/language.service';
import { formatParisTime } from '../../shared/date/paris-time';

const refreshIntervalInMilliseconds = 1000;

@Component({
  selector: 'app-clock',
  template: '<time>{{ time() }}</time>',
  styleUrl: './clock.css',
})
export class Clock {
  private readonly language = inject(LanguageService);
  private readonly now = toSignal(
    timer(0, refreshIntervalInMilliseconds).pipe(map(() => new Date())),
    { initialValue: new Date() },
  );

  protected readonly time = computed(() => formatParisTime(this.now(), this.language.current()));
}
