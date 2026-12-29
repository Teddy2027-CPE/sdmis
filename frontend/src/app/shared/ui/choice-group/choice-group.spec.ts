import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ChoiceGroup } from './choice-group';

describe('ChoiceGroup', () => {
  let fixture: ComponentFixture<ChoiceGroup>;
  let element: HTMLElement;

  beforeEach(async () => {
    fixture = TestBed.createComponent(ChoiceGroup);
    fixture.componentRef.setInput('legend', 'Severity');
    fixture.componentRef.setInput('choices', [
      { value: '1', label: 'Low' },
      { value: '2', label: 'Medium', hint: '1 fire engine' },
    ]);
    element = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
  });

  it('selects the clicked choice only', async () => {
    const [low, medium] = element.querySelectorAll('input');

    low?.click();
    medium?.click();
    await fixture.whenStable();

    expect(fixture.componentInstance.selected()).toBe('2');
    expect([low?.checked, medium?.checked]).toEqual([false, true]);
  });

  it('links the error to the group', async () => {
    fixture.componentRef.setInput('error', 'Choose a severity');
    await fixture.whenStable();

    const errorId = element.querySelector('fieldset')?.getAttribute('aria-describedby');

    expect(element.querySelector(`[id="${errorId}"]`)?.textContent).toBe('Choose a severity');
  });
});
