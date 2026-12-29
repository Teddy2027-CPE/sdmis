import { formatParisTime } from './paris-time';

describe('formatParisTime', () => {
  it('converts UTC to Paris time, in winter and in summer', () => {
    expect(formatParisTime(new Date('2026-12-09T14:30:00Z'), 'fr')).toBe('15:30');
    expect(formatParisTime(new Date('2026-07-09T14:30:00Z'), 'en')).toBe('16:30');
  });
});
