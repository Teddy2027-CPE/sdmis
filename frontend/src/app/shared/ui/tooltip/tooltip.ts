import {
  OverlayRef,
  createFlexibleConnectedPositionStrategy,
  createOverlayRef,
} from '@angular/cdk/overlay';
import { ComponentPortal } from '@angular/cdk/portal';
import {
  Component,
  DestroyRef,
  Directive,
  ElementRef,
  Injector,
  inject,
  input,
  inputBinding,
} from '@angular/core';

const showDelayInMilliseconds = 400;
/** Laisse le temps d'amener la souris sur l'infobulle, pour la lire ou l'agrandir. */
const hideDelayInMilliseconds = 100;
const gapInPixels = 8;

@Component({
  selector: 'app-tooltip-bubble',
  template: '{{ text() }}',
  styleUrl: './tooltip.css',
  host: { 'aria-hidden': 'true' },
})
export class TooltipBubble {
  readonly text = input.required<string>();
}

/** Nomme un élément sans texte visible et montre ce nom au survol ou au clavier. */
@Directive({
  selector: '[appTooltip]',
  host: {
    '[attr.aria-label]': 'appTooltip()',
    '(pointerenter)': 'onPointerEnter($event)',
    '(pointerleave)': 'hideSoon()',
    '(pointerdown)': 'hide()',
    '(focus)': 'onFocus()',
    '(blur)': 'hide()',
  },
})
export class Tooltip {
  readonly appTooltip = input.required<string>();

  private readonly element = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;
  private readonly injector = inject(Injector);
  private overlay: OverlayRef | null = null;
  private pending: ReturnType<typeof setTimeout> | undefined;

  constructor() {
    inject(DestroyRef).onDestroy(() => this.hide());
  }

  protected onPointerEnter({ pointerType }: PointerEvent): void {
    if (pointerType !== 'touch') {
      this.schedule(() => this.show(), this.overlay ? 0 : showDelayInMilliseconds);
    }
  }

  protected onFocus(): void {
    if (this.element.matches(':focus-visible')) {
      this.show();
    }
  }

  protected hideSoon(): void {
    this.schedule(() => this.hide(), hideDelayInMilliseconds);
  }

  protected hide(): void {
    clearTimeout(this.pending);
    this.overlay?.dispose();
    this.overlay = null;
  }

  private show(): void {
    clearTimeout(this.pending);
    if (this.overlay) {
      return;
    }
    const overlay = createOverlayRef(this.injector, {
      positionStrategy: this.createPosition(),
    });
    overlay.attach(
      new ComponentPortal(TooltipBubble, null, this.injector, null, [
        inputBinding('text', this.appTooltip),
      ]),
    );
    overlay.overlayElement.addEventListener('pointerenter', () => clearTimeout(this.pending));
    overlay.overlayElement.addEventListener('pointerleave', () => this.hideSoon());
    overlay.keydownEvents().subscribe(({ key }) => {
      if (key === 'Escape') {
        this.hide();
      }
    });
    this.overlay = overlay;
  }

  private schedule(action: () => void, delay: number): void {
    clearTimeout(this.pending);
    this.pending = setTimeout(action, delay);
  }

  private createPosition() {
    return createFlexibleConnectedPositionStrategy(this.injector, this.element)
      .withPush(true)
      .withViewportMargin(gapInPixels)
      .withPositions([
        {
          originX: 'center',
          originY: 'top',
          overlayX: 'center',
          overlayY: 'bottom',
          offsetY: -gapInPixels,
        },
        {
          originX: 'center',
          originY: 'bottom',
          overlayX: 'center',
          overlayY: 'top',
          offsetY: gapInPixels,
        },
      ]);
  }
}
