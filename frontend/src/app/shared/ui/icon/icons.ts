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
  expand: { outline: 'M7 10l5 5 5-5' },
  check: { outline: 'M5 12.5l4.5 4.5L19 7.5' },
  location: {
    outline: 'M15.3 17.3c2-2.3 3.3-4.7 3.3-7.1a6.6 6.6 0 0 0-13.2 0c0 3.5 2.7 7 6.6 10.8',
    accent: 'M12 7.9a2.3 2.3 0 1 1-2.3 2.3',
  },
  warning: { outline: 'M9.5 19.8H3L12 4l9 15.8h-7.5', accent: 'M12 9.3v4.2M12 16.7v.1' },
  incident: { outline: 'M12 3a9 9 0 1 1-7 3.3', accent: 'M12 7.5v5.5M12 16.4v.1' },
  'house-fire': {
    outline: 'M4 14V10.8L12 4l8 6.8V20H15.5M4 17.5V20H8.5',
    accent:
      'M12.6 9.5c0 2.6 2.9 3.7 2.9 6.5a3.4 3.4 0 0 1-6.8 0c0-1.5.7-2.4 1.5-3.2.3.9.8 1.5 1.5 1.8-.2-1.9 0-3.7.9-5.1Z',
  },
  'medical-assistance': {
    outline: 'M10.6 3.8A3.7 3.7 0 1 0 13.6 5.4M4 20.5a8 8 0 0 1 9.5-7.8',
    accent: 'M17.5 14v6.6M14.2 17.3h6.6',
  },
  'road-accident': {
    outline:
      'M8.5 18h6M4.5 18H2.5v-3.6l2.3-1.2L7 9h6.3l2.9 4 2.3.9V16M6.5 17a1 1 0 1 1 0 2a1 1 0 0 1 0-2M16.9 17a1 1 0 1 1 0 2a1 1 0 0 1 0-2',
    accent: 'M18.5 5.5 17.3 8.6M22 8l-2.8 1.7M22.3 12.5l-3-.2',
  },
  wildfire: {
    outline: 'M9.8 1.9 6.6 6.6H8.3L5.2 11.5h1.8L3.6 17.3h6.2V21.8M9.8 1.9l3.2 4.7H11.3l2.1 3.3',
    accent:
      'M17.1 11.7c0 2.65 2.97 3.71 2.97 6.57a3.5 3.5 0 0 1-7 0c0-1.59.74-2.54 1.59-3.29.32.95.85 1.48 1.59 1.8-.21-1.91 0-3.6.85-5.09Z',
  },
  'miscellaneous-operation': {
    outline: 'M5.5 13.5v-3.7L12 4.3l6.5 5.5v3.7',
    accent:
      'M2.8 17c1.5-1.4 3.1-1.4 4.6 0s3.1 1.4 4.6 0 3.1-1.4 4.6 0 3.1 1.4 4.6 0M7.4 21c1.5 1.2 3.1 1.2 4.6 0s3.1-1.2 4.6 0',
  },
} as const satisfies Record<string, IconShape>;

export type IconName = keyof typeof icons;

export function isIconName(name: string): name is IconName {
  return Object.hasOwn(icons, name);
}
