import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Select } from './select';

describe('Select', () => {
  let fixture: ComponentFixture<Select>;
  let element: HTMLElement;

  beforeEach(async () => {
    fixture = TestBed.createComponent(Select);
    fixture.componentRef.setInput('label', 'Station');
    fixture.componentRef.setInput('placeholder', 'All stations');
    fixture.componentRef.setInput('options', [
      { value: '1', label: 'Part-Dieu' },
      { value: '2', label: 'Gerland' },
    ]);
    element = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
  });

  function findButton(): HTMLButtonElement {
    return element.querySelector('button')!;
  }

  async function openOptions(): Promise<HTMLElement[]> {
    findButton().click();
    await fixture.whenStable();
    return [...document.querySelectorAll<HTMLElement>('[role="menuitemradio"]')];
  }

  it('shows the chosen option and closes the menu', async () => {
    expect(findButton().textContent.trim()).toBe('All stations');

    const options = await openOptions();
    options.find((option) => option.textContent.trim() === 'Gerland')?.click();
    await fixture.whenStable();

    expect(fixture.componentInstance.selected()).toBe('2');
    expect(findButton().textContent.trim()).toBe('Gerland');
    expect(document.querySelector('[role="menu"]')).toBeNull();
  });

  it('checks the current option only', async () => {
    fixture.componentRef.setInput('selected', '1');
    await fixture.whenStable();

    const options = await openOptions();

    expect(options.map((option) => option.getAttribute('aria-checked'))).toEqual(['true', 'false']);
    expect(options.map((option) => option.querySelector('app-icon') !== null)).toEqual([
      true,
      false,
    ]);
  });

  it('links the label and the error to the button', async () => {
    fixture.componentRef.setInput('error', 'Choose a station');
    await fixture.whenStable();

    const labelIds = findButton().getAttribute('aria-labelledby')?.split(' ') ?? [];
    const errorId = findButton().getAttribute('aria-describedby');

    expect(labelIds.map((id) => document.getElementById(id)?.textContent.trim())).toEqual([
      'Station',
      'All stations',
    ]);
    expect(document.getElementById(errorId!)?.textContent).toBe('Choose a station');
  });
});
