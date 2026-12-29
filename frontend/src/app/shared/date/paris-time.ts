import type { SupportedLanguage } from '../../core/language/supported-languages';

const timeOptions: Intl.DateTimeFormatOptions = {
  timeZone: 'Europe/Paris',
  hour: '2-digit',
  minute: '2-digit',
};

const timeFormats: Record<SupportedLanguage, Intl.DateTimeFormat> = {
  fr: new Intl.DateTimeFormat('fr-FR', timeOptions),
  en: new Intl.DateTimeFormat('en-GB', timeOptions),
};

export function formatParisTime(date: Date, language: SupportedLanguage): string {
  return timeFormats[language].format(date);
}
