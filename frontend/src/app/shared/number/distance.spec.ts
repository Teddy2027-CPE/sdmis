import { formatDistance } from './distance';

describe('formatDistance', () => {
  it.each([
    { language: 'fr' as const, expected: '2,6 km' },
    { language: 'en' as const, expected: '2.6 km' },
  ])('writes kilometers in $language', ({ language, expected }) => {
    expect(formatDistance(2620, language).replace(/\s/u, ' ')).toBe(expected);
  });
});
