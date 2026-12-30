import * as zod from 'zod';

const themeSchema = zod.enum(['light', 'dark']);

export type Theme = zod.infer<typeof themeSchema>;

export const themeChoices = ['light', 'dark', 'device'] as const;

export type ThemeChoice = (typeof themeChoices)[number];

const cookieName = 'sdmis.theme';
const oneYearInSeconds = 31_536_000;

export function readThemeChoice(): ThemeChoice {
  const cookie = document.cookie.split('; ').find((entry) => entry.startsWith(`${cookieName}=`));
  return themeSchema.safeParse(cookie?.slice(cookieName.length + 1)).data ?? 'device';
}

export function saveThemeChoice(choice: ThemeChoice, sharedDomain: string | null): void {
  const lifetime = choice === 'device' ? 0 : oneYearInSeconds;
  const domain = sharedDomain ? `; domain=${sharedDomain}` : '';
  const secure = location.protocol === 'https:' ? '; secure' : '';
  document.cookie = `${cookieName}=${choice}; path=/; max-age=${lifetime}; samesite=lax${domain}${secure}`;
}

/** Domaine commun aux deux adresses, pour que la page de connexion et l'App QG partagent le choix. */
export function findSharedDomain(firstHost: string, secondHost: string): string | null {
  if (firstHost === secondHost) {
    return null;
  }
  let domain = firstHost;
  while (domain.includes('.') && !`.${secondHost}`.endsWith(`.${domain}`)) {
    domain = domain.slice(domain.indexOf('.') + 1);
  }
  return domain.includes('.') ? domain : null;
}

export function darkDevice(): MediaQueryList {
  return matchMedia('(prefers-color-scheme: dark)');
}

export function resolveTheme(choice: ThemeChoice, isDeviceDark: boolean): Theme {
  if (choice === 'device') {
    return isDeviceDark ? 'dark' : 'light';
  }
  return choice;
}

export function showTheme(theme: Theme): void {
  document.documentElement.dataset['theme'] = theme;
}
