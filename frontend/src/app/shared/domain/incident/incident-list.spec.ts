import { TestBed } from '@angular/core/testing';
import { createIncident } from '../../../../testing/incidents';
import { provideTestTranslations } from '../../../../testing/translations';
import { LanguageService } from '../../../core/language/language.service';
import { IncidentList } from './incident-list';

describe('IncidentList', () => {
  it('describes each incident, at Paris time', async () => {
    TestBed.configureTestingModule({ providers: [provideTestTranslations()] });
    await TestBed.inject(LanguageService).choose('fr');
    const fixture = TestBed.createComponent(IncidentList);
    fixture.componentRef.setInput('heading', 'Incidents ouverts');
    fixture.componentRef.setInput('incidents', [
      createIncident({ id: 1 }),
      createIncident({ id: 2, address: '27 rue Paul Bert' }),
    ]);
    await fixture.whenStable();
    const element = fixture.nativeElement as HTMLElement;

    const lines = [...element.querySelectorAll('li')].map((item) =>
      [...item.querySelectorAll('h3, p')].map((line) => line.textContent.trim()),
    );

    expect(element.querySelector('.count')?.textContent).toBe('2');
    expect(lines).toEqual([
      ["Incendie d'habitation", 'Gravité 2, déclaré à 14:32', 'Proposition en calcul'],
      [
        "Incendie d'habitation",
        '27 rue Paul Bert',
        'Gravité 2, déclaré à 14:32',
        'Proposition en calcul',
      ],
    ]);
  });
});
