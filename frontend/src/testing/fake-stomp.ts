import { Provider } from '@angular/core';
import { RxStomp, RxStompConfig, RxStompState } from '@stomp/rx-stomp';
import { BehaviorSubject, Subject, filter } from 'rxjs';

export class FakeStomp {
  private readonly topics = new Map<string, Subject<{ body: string }>>();
  readonly connectionState$ = new BehaviorSubject(RxStompState.CLOSED);
  readonly connected$ = this.connectionState$.pipe(filter((state) => state === RxStompState.OPEN));
  readonly activate = vi.fn();
  readonly deactivate = vi.fn().mockResolvedValue(undefined);
  config: RxStompConfig = {};

  configure(config: RxStompConfig): void {
    this.config = { ...this.config, ...config };
  }

  watch(topic: string) {
    return this.findTopic(topic).asObservable();
  }

  open(): void {
    this.connectionState$.next(RxStompState.OPEN);
  }

  close(): void {
    this.connectionState$.next(RxStompState.CLOSED);
  }

  receive(topic: string, content: unknown): void {
    this.findTopic(topic).next({ body: JSON.stringify(content) });
  }

  private findTopic(topic: string): Subject<{ body: string }> {
    const existingTopic = this.topics.get(topic) ?? new Subject<{ body: string }>();
    this.topics.set(topic, existingTopic);
    return existingTopic;
  }
}

export function provideFakeStomp(stomp: FakeStomp): Provider {
  return { provide: RxStomp, useValue: stomp };
}
