import { TestBed } from '@angular/core/testing';
import { RxStomp } from '@stomp/rx-stomp';
import * as zod from 'zod';
import { createFakeKeycloak, provideFakeKeycloak } from '../../../testing/fake-keycloak';
import { FakeStomp, provideFakeStomp } from '../../../testing/fake-stomp';
import { provideTestTranslations } from '../../../testing/translations';
import { RUNTIME_CONFIG } from '../config/runtime-config';
import { RealtimeService } from './realtime.service';

const topic = '/topic/test';
const messageSchema = zod.object({ value: zod.number() });

describe('RealtimeService', () => {
  let stomp: FakeStomp;
  let realtime: RealtimeService;

  beforeEach(() => {
    vi.useFakeTimers();
    stomp = new FakeStomp();
    TestBed.configureTestingModule({
      providers: [
        provideTestTranslations(),
        provideFakeKeycloak(createFakeKeycloak('operator')),
        provideFakeStomp(stomp),
        { provide: RUNTIME_CONFIG, useValue: { apiUrl: 'https://api.example.test/api/v1' } },
      ],
    });
    realtime = TestBed.inject(RealtimeService);
  });

  afterEach(() => {
    vi.useRealTimers();
    vi.restoreAllMocks();
  });

  it('connects to the API with a fresh token', async () => {
    expect(stomp.config.brokerURL).toBe('wss://api.example.test/ws/control-room');
    expect(stomp.activate).toHaveBeenCalledOnce();

    await stomp.config.beforeConnect?.(stomp as unknown as RxStomp);

    expect(stomp.config.connectHeaders).toEqual({ Authorization: 'Bearer access-token' });
  });

  it('reports an interruption that lasts', () => {
    stomp.open();
    vi.advanceTimersByTime(5000);
    stomp.close();
    vi.advanceTimersByTime(1000);
    expect(realtime.isInterrupted()).toBe(false);

    vi.advanceTimersByTime(1500);
    expect(realtime.isInterrupted()).toBe(true);
    expect(realtime.interruptedSince()).not.toBeNull();

    stomp.open();
    expect(realtime.isInterrupted()).toBe(false);
  });

  it('skips a message that does not match the DTO and keeps listening', () => {
    vi.spyOn(console, 'error').mockReturnValue();
    const received: unknown[] = [];
    realtime.watch(topic, messageSchema).subscribe((message) => received.push(message));

    stomp.receive(topic, { value: 'wrong' });
    stomp.receive(topic, { value: 2 });

    expect(received).toEqual([{ value: 2 }]);
    expect(console.error).toHaveBeenCalledOnce();
  });
});
