import { Subject } from 'rxjs';
import { followSnapshot } from './follow-snapshot';

describe('followSnapshot', () => {
  it('applies the messages received before and after the snapshot', () => {
    const snapshot$ = new Subject<string>();
    const messages$ = new Subject<string>();
    const values: string[] = [];
    followSnapshot(snapshot$, messages$, (snapshot, message) => `${snapshot} ${message}`).subscribe(
      (value) => values.push(value),
    );

    messages$.next('early');
    snapshot$.next('snapshot');
    messages$.next('late');

    expect(values).toEqual(['snapshot early', 'snapshot early late']);
  });
});
