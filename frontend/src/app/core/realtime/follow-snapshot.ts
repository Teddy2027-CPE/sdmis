import { Observable, distinctUntilChanged, filter, map, merge, scan } from 'rxjs';

interface FollowedState<Snapshot, Message> {
  readonly snapshot: Snapshot | null;
  readonly earlyMessages: readonly Message[];
}

export function followSnapshot<Snapshot, Message>(
  snapshot$: Observable<Snapshot>,
  messages$: Observable<Message>,
  apply: (snapshot: Snapshot, message: Message) => Snapshot,
): Observable<Snapshot> {
  const changes$ = merge(
    messages$.pipe(map((message) => ({ message }))),
    snapshot$.pipe(map((snapshot) => ({ snapshot }))),
  );
  const initialState: FollowedState<Snapshot, Message> = { snapshot: null, earlyMessages: [] };
  return changes$.pipe(
    scan((state, change) => {
      if ('snapshot' in change) {
        const upToDateSnapshot = state.earlyMessages.reduce(
          (snapshot, message) => apply(snapshot, message),
          change.snapshot,
        );
        return { snapshot: upToDateSnapshot, earlyMessages: [] };
      }
      return state.snapshot === null
        ? { snapshot: null, earlyMessages: [...state.earlyMessages, change.message] }
        : { snapshot: apply(state.snapshot, change.message), earlyMessages: [] };
    }, initialState),
    map(({ snapshot }) => snapshot),
    filter((snapshot) => snapshot !== null),
    distinctUntilChanged(),
  );
}
