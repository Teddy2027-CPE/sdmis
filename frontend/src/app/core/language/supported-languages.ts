import * as zod from 'zod';

export const supportedLanguages = ['fr', 'en'] as const;

const supportedLanguageSchema = zod.enum(supportedLanguages);

export type SupportedLanguage = zod.infer<typeof supportedLanguageSchema>;

export const defaultLanguage: SupportedLanguage = 'fr';

export function isSupportedLanguage(value: unknown): value is SupportedLanguage {
  return supportedLanguageSchema.safeParse(value).success;
}
