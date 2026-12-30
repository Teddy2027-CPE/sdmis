import { isPublicPage } from './navigation';

describe('isPublicPage', () => {
  it.each([
    { address: '/legal-notice', expected: true },
    { address: '/legal-notice?source=sign-in', expected: true },
    { address: '/legal-notice#data', expected: true },
    { address: '/legal-notice-draft', expected: false },
    { address: '/map', expected: false },
    { address: '', expected: false },
  ])('answers $expected for "$address"', ({ address, expected }) => {
    expect(isPublicPage(address)).toBe(expected);
  });
});
