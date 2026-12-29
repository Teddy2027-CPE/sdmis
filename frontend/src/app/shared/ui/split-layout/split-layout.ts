import { Component } from '@angular/core';

@Component({
  selector: 'app-split-layout',
  template: '<ng-content select="app-panel" /><ng-content />',
  styleUrl: './split-layout.css',
})
export class SplitLayout {}
