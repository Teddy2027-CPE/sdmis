import { DestroyRef, Injectable, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { RxStomp, RxStompState } from '@stomp/rx-stomp';
import {
  EMPTY,
  Observable,
  distinctUntilChanged,
  map,
  merge,
  mergeMap,
  of,
  switchMap,
  timer,
} from 'rxjs';
import * as zod from 'zod';
import { parseDto } from '../api/dto';
import { AuthenticationService } from '../auth/authentication.service';
import { RUNTIME_CONFIG } from '../config/runtime-config';
import { toControlRoomAddress } from './control-room-address';

const heartbeatInMilliseconds = 10_000;
const reconnectionDelayInMilliseconds = 2000;
const toleratedInterruptionInMilliseconds = 2000;

@Injectable({ providedIn: 'root' })
export class RealtimeService {
  private readonly authentication = inject(AuthenticationService);
  private readonly stomp = inject(RxStomp);
  private readonly lastConnectionTime = signal<Date | null>(null);
  private readonly isOpen$ = this.stomp.connectionState$.pipe(
    map((state) => state === RxStompState.OPEN),
    distinctUntilChanged(),
  );

  readonly connected$ = this.stomp.connected$;
  readonly interruptedSince = this.lastConnectionTime.asReadonly();
  readonly isInterrupted = toSignal(
    this.isOpen$.pipe(
      switchMap((isOpen) =>
        isOpen ? of(false) : timer(toleratedInterruptionInMilliseconds).pipe(map(() => true)),
      ),
    ),
    { initialValue: false },
  );

  constructor() {
    this.stomp.configure({
      brokerURL: toControlRoomAddress(inject(RUNTIME_CONFIG).apiUrl),
      heartbeatIncoming: heartbeatInMilliseconds,
      heartbeatOutgoing: heartbeatInMilliseconds,
      reconnectDelay: reconnectionDelayInMilliseconds,
      beforeConnect: async (stomp) => {
        stomp.configure({ connectHeaders: await this.createConnectHeaders() });
      },
    });
    this.isOpen$.pipe(takeUntilDestroyed()).subscribe((isOpen) => {
      this.lastConnectionTime.update((previousTime) =>
        isOpen || previousTime ? new Date() : null,
      );
    });
    inject(DestroyRef).onDestroy(() => void this.stomp.deactivate());
    this.stomp.activate();
  }

  watch<Content>(topic: string, schema: zod.ZodType<Content>): Observable<Content> {
    return this.stomp.watch(topic).pipe(
      mergeMap(({ body }) => {
        try {
          return of(parseDto(schema, JSON.parse(body), `a message of ${topic}`));
        } catch (error) {
          console.error(error);
          return EMPTY;
        }
      }),
    );
  }

  reloadOnChange<Message, Content>(
    topic: string,
    messageSchema: zod.ZodType<Message>,
    load: () => Observable<Content>,
  ): Observable<Content> {
    return merge(of('start'), this.connected$, this.watch(topic, messageSchema)).pipe(
      switchMap(load),
    );
  }

  private async createConnectHeaders(): Promise<Record<string, string>> {
    try {
      return { Authorization: `Bearer ${await this.authentication.getValidToken()}` };
    } catch (error) {
      console.error('Unable to refresh the token', error);
      return {};
    }
  }
}
