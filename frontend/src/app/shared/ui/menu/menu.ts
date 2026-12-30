import { CdkMenu, CdkMenuGroup, CdkMenuItem, CdkMenuItemRadio } from '@angular/cdk/menu';
import { Component, booleanAttribute, inject, input } from '@angular/core';
import { Icon } from '../icon/icon';

@Component({
  selector: '[appMenu]',
  template: '<ng-content />',
  styleUrl: './menu.css',
  hostDirectives: [CdkMenu],
})
export class Menu {}

@Component({
  selector: 'app-menu-group',
  template: `
    @if (heading()) {
      <p aria-hidden="true">{{ heading() }}</p>
    }
    <ng-content />
  `,
  styleUrl: './menu-group.css',
  hostDirectives: [CdkMenuGroup],
  host: { '[attr.aria-label]': 'heading()' },
})
export class MenuGroup {
  readonly heading = input<string | null>(null);
}

/** Une action du menu. */
@Component({
  selector: 'button[appMenuItem]',
  template: '<ng-content />',
  styleUrl: './menu-item.css',
  hostDirectives: [{ directive: CdkMenuItem, outputs: ['cdkMenuItemTriggered: chosen'] }],
  host: { '[class.separated]': 'separated()' },
})
export class MenuItem {
  readonly separated = input(false, { transform: booleanAttribute });
}

/** Une option parmi plusieurs : celle qui est choisie porte une coche. */
@Component({
  selector: 'button[appMenuChoice]',
  imports: [Icon],
  template: `
    <ng-content />
    @if (item.checked) {
      <app-icon name="check" [size]="18" />
    }
  `,
  styleUrl: './menu-item.css',
  hostDirectives: [
    {
      directive: CdkMenuItemRadio,
      inputs: ['cdkMenuItemChecked: checked'],
      outputs: ['cdkMenuItemTriggered: chosen'],
    },
  ],
})
export class MenuChoice {
  protected readonly item = inject(CdkMenuItemRadio);
}
