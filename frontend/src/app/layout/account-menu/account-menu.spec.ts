import { ComponentFixture, TestBed } from '@angular/core/testing';
import {
  FakeKeycloak,
  createFakeKeycloak,
  provideFakeKeycloak,
} from '../../../testing/fake-keycloak';
import { provideTestTranslations } from '../../../testing/translations';
import { FakeTheme, createFakeTheme, provideFakeTheme } from '../../../testing/fake-theme';
import { AuthenticationService } from '../../core/auth/authentication.service';
import { LanguageService } from '../../core/language/language.service';
import { AccountMenu } from './account-menu';

describe('AccountMenu', () => {
  let keycloak: FakeKeycloak;
  let theme: FakeTheme;
  let fixture: ComponentFixture<AccountMenu>;

  beforeEach(async () => {
    keycloak = createFakeKeycloak('operator');
    theme = createFakeTheme();
    TestBed.configureTestingModule({
      providers: [
        provideTestTranslations(),
        provideFakeTheme(theme),
        provideFakeKeycloak(keycloak),
      ],
    });
    await TestBed.inject(LanguageService).choose('fr');
    await TestBed.inject(AuthenticationService).start({ signInRequired: true });
    fixture = TestBed.createComponent(AccountMenu);
    await fixture.whenStable();
  });

  async function clickItem(label: string): Promise<void> {
    fixture.nativeElement.querySelector('button').click();
    await fixture.whenStable();
    const items = [...document.querySelectorAll<HTMLElement>('[role="menu"] button')];
    items.find((item) => item.textContent.trim() === label)?.click();
    await fixture.whenStable();
  }

  it('changes the language', async () => {
    await clickItem('English');

    await vi.waitFor(() => expect(TestBed.inject(LanguageService).current()).toBe('en'));
    await fixture.whenStable();
    expect(fixture.nativeElement.querySelector('button').getAttribute('aria-label')).toBe(
      "L. Martin's account",
    );
  });

  it('changes the theme', async () => {
    await clickItem('Sombre');

    expect(theme.choose).toHaveBeenCalledExactlyOnceWith('dark');
  });

  it('signs the user out', async () => {
    await clickItem('Se déconnecter');

    expect(keycloak.logout).toHaveBeenCalledOnce();
  });
});
