export interface IconShape {
  readonly outline: string;
  readonly accent?: string;
}

export const icons = {
  map: {
    outline: 'M9 17.2 3.5 19.5V6.3L9 4l6 2.5 5.5-2.3v13.3L15 19.8',
    accent: 'M9 8v5.3M15 10.5v5.3',
  },
  missions: { outline: 'M8.5 20H4V5.5h16V20h-7.5M4 10.3h16', accent: 'M8 3v4M16 3v4' },
  history: {
    outline: 'M4.5 8.5A8.5 8.5 0 1 1 3.6 13M4 4v4.7h4.7',
    accent: 'M12 8v4.5l3.2 1.9',
  },
  'reference-data': { outline: 'M4.5 10.5V20h15v-9.5M8 10H3V4.5h18V10h-9', accent: 'M10 14.5h4' },
  accounts: {
    outline: 'M9 4.2a3.7 3.7 0 1 1-2.6 1.1M2.5 20a6.5 6.5 0 0 1 10.6-5',
    accent: 'M16.2 4.6a3.6 3.6 0 0 1 0 6.6M17.5 14.3a6.5 6.5 0 0 1 4 5.7',
  },
  account: { outline: 'M12 4a4 4 0 1 1-2.9 1.2', accent: 'M4.5 20.5a7.5 7.5 0 0 1 15 0' },
  recenter: {
    outline: 'M12 6a6 6 0 1 1-4.2 1.7',
    accent: 'M12 2v3.5M12 18.5V22M2 12h3.5M18.5 12H22',
  },
  plus: { outline: 'M12 4.5v15M4.5 12h15' },
  minus: { outline: 'M4.5 12h15' },
  disconnected: {
    outline:
      'M12 14.5v6.2M8.5 20.7h7M8 11.3a4.7 4.7 0 0 1-.6-3.8M5.9 15.1a8.7 8.7 0 0 1-1.7-7.6M15.3 5.7a4.7 4.7 0 0 1 1.2 4.6M18.1 2.9a8.7 8.7 0 0 1 1.7 9.8',
    accent: 'M3.5 3.5l17 17',
  },
  check: { outline: 'M5 12.5l4.5 4.5L19 7.5' },
} as const satisfies Record<string, IconShape>;

export type IconName = keyof typeof icons;
