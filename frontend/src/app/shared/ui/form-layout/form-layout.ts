import { Component } from '@angular/core';

@Component({
  selector: 'form[appFormLayout]',
  template: `
    <ng-content />
    <div class="actions"><ng-content select="[formActions]" /></div>
  `,
  styleUrl: './form-layout.css',
  host: { novalidate: '' },
})
export class FormLayout {}
