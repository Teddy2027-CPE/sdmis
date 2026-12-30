import { Component, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Tooltip } from './tooltip';

@Component({
  imports: [Tooltip],
  template: '<button type="button" [appTooltip]="text()"></button>',
})
class TooltipHost {
  readonly text = signal('Zoom in');
}

function readBubble(): string | undefined {
  TestBed.tick();
  return document.querySelector('app-tooltip-bubble')?.textContent;
}

describe('Tooltip', () => {
  let fixture: ComponentFixture<TooltipHost>;
  let button: HTMLButtonElement;

  beforeEach(() => {
    vi.useFakeTimers();
    fixture = TestBed.createComponent(TooltipHost);
    fixture.detectChanges();
    button = (fixture.nativeElement as HTMLElement).querySelector('button')!;
  });

  afterEach(() => vi.useRealTimers());

  function point(type: string, pointerType = 'mouse', target: Element = button): void {
    target.dispatchEvent(new PointerEvent(type, { pointerType }));
  }

  it('names the element', () => {
    expect(button.getAttribute('aria-label')).toBe('Zoom in');
    expect(button.hasAttribute('title')).toBe(false);
  });

  it('appears after a short hover, then disappears', () => {
    point('pointerenter');
    expect(readBubble()).toBeUndefined();
    vi.advanceTimersByTime(400);
    expect(readBubble()).toBe('Zoom in');

    point('pointerleave');
    vi.advanceTimersByTime(100);
    expect(readBubble()).toBeUndefined();
  });

  it('stays while the mouse is on it', () => {
    point('pointerenter');
    vi.advanceTimersByTime(400);
    readBubble();

    point('pointerleave');
    point('pointerenter', 'mouse', document.querySelector('.cdk-overlay-pane')!);
    vi.advanceTimersByTime(1000);

    expect(readBubble()).toBe('Zoom in');
  });

  it('follows a text that changes', () => {
    point('pointerenter');
    vi.advanceTimersByTime(400);
    readBubble();

    fixture.componentInstance.text.set('Zoom out');

    expect(readBubble()).toBe('Zoom out');
  });

  it.each([
    ['a click', () => point('pointerdown')],
    [
      'the Escape key',
      () =>
        document.body.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true })),
    ],
    ['the removal of the element', () => fixture.destroy()],
  ])('closes with %s', (_cause, close) => {
    point('pointerenter');
    vi.advanceTimersByTime(400);
    expect(readBubble()).toBe('Zoom in');

    close();

    expect(readBubble()).toBeUndefined();
  });

  it('ignores a touch', () => {
    point('pointerenter', 'touch');
    vi.advanceTimersByTime(1000);

    expect(readBubble()).toBeUndefined();
  });
});
