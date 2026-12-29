import { Component, ViewEncapsulation } from '@angular/core';

@Component({
  selector: 'table[appTable]',
  template: '<ng-content />',
  styleUrl: './table.css',
  encapsulation: ViewEncapsulation.None,
  host: { class: 'app-table' },
})
export class Table {}
