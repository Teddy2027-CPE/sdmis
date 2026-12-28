import english from './en.json';
import french from './fr.json';

function flatten(texts: object, prefix = '', result = new Map<string, unknown>()) {
  for (const [name, value] of Object.entries(texts)) {
    if (typeof value === 'object') {
      flatten(value, `${prefix}${name}.`, result);
    } else {
      result.set(`${prefix}${name}`, value);
    }
  }
  return result;
}

describe('translations', () => {
  const frenchTexts = flatten(french);
  const englishTexts = flatten(english);

  it('has the same keys in French and in English', () => {
    expect(new Set(englishTexts.keys())).toEqual(new Set(frenchTexts.keys()));
  });

  it('has no empty text', () => {
    const texts = [...frenchTexts, ...englishTexts];

    expect(texts.filter(([, text]) => String(text).trim() === '')).toEqual([]);
  });
});
