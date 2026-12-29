import type { SupportedLanguage } from '../../core/language/supported-languages';

const metersPerKilometer = 1000;

export function formatDistance(meters: number, language: SupportedLanguage): string {
  return new Intl.NumberFormat(language, {
    style: 'unit',
    unit: 'kilometer',
    maximumFractionDigits: 1,
  }).format(meters / metersPerKilometer);
}
