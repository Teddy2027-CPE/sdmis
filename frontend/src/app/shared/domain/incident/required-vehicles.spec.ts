import { TestBed } from '@angular/core/testing';
import { TranslocoService } from '@jsverse/transloco';
import { provideTestTranslations } from '../../../../testing/translations';
import { LanguageService } from '../../../core/language/language.service';
import type { SupportedLanguage } from '../../../core/language/supported-languages';
import { describeRequiredVehicles } from './required-vehicles';

async function describeIn(
  language: SupportedLanguage,
  vehicles: readonly [string, number][],
): Promise<string> {
  TestBed.configureTestingModule({ providers: [provideTestTranslations()] });
  await TestBed.inject(LanguageService).choose(language);
  const transloco = TestBed.inject(TranslocoService);
  return describeRequiredVehicles(
    vehicles.map(([vehicleTypeCode, quantity]) => ({ severity: 3, vehicleTypeCode, quantity })),
    language,
    (key) => transloco.translate(key),
  );
}

describe('describeRequiredVehicles', () => {
  it('lists the vehicles in the chosen language', async () => {
    const vehicles: [string, number][] = [
      ['FPT', 2],
      ['EPA', 1],
      ['VSAV', 1],
    ];

    await expect(describeIn('fr', vehicles)).resolves.toBe('2 fourgons, 1 échelle et 1 VSAV');
    TestBed.resetTestingModule();
    await expect(describeIn('en', vehicles)).resolves.toBe(
      '2 fire engines, 1 ladder, and 1 ambulance',
    );
  });

  it('shows the code of a type added by the administrator', async () => {
    await expect(describeIn('fr', [['DRONE', 1]])).resolves.toBe('1 DRONE');
  });
});
