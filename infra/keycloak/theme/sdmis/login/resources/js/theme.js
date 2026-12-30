const themeCookie = 'sdmis.theme';
const oneYearInSeconds = 31_536_000;
const darkDevice = window.matchMedia('(prefers-color-scheme: dark)');

function readChosenTheme() {
  const cookie = document.cookie.split('; ').find((entry) => entry.startsWith(`${themeCookie}=`));
  const theme = cookie?.slice(themeCookie.length + 1);
  return ['light', 'dark'].includes(theme) ? theme : null;
}

function showTheme() {
  document.documentElement.dataset.theme = readChosenTheme() ?? (darkDevice.matches ? 'dark' : 'light');
}

// Même calcul que findSharedDomain (frontend/src/app/core/theme/theme.ts).
function findSharedDomain(firstHost, secondHost) {
  if (firstHost === secondHost) {
    return null;
  }
  let domain = firstHost;
  while (domain.includes('.') && !`.${secondHost}`.endsWith(`.${domain}`)) {
    domain = domain.slice(domain.indexOf('.') + 1);
  }
  return domain.includes('.') ? domain : null;
}

function saveTheme(theme, applicationAddress) {
  const sharedDomain = findSharedDomain(location.hostname, new URL(applicationAddress).hostname);
  const domain = sharedDomain ? `; domain=${sharedDomain}` : '';
  const secure = location.protocol === 'https:' ? '; secure' : '';
  document.cookie = `${themeCookie}=${theme}; path=/; max-age=${oneYearInSeconds}; samesite=lax${domain}${secure}`;
}

showTheme();
darkDevice.addEventListener('change', showTheme);

document.addEventListener('click', (event) => {
  const button = event.target.closest('.theme-button');
  if (button) {
    const nextTheme = document.documentElement.dataset.theme === 'dark' ? 'light' : 'dark';
    saveTheme(nextTheme, button.dataset.applicationAddress);
    showTheme();
  }
});
