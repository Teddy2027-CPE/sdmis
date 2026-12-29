import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { MainMenu } from '../main-menu/main-menu';

@Component({
  selector: 'app-shell',
  imports: [MainMenu, RouterOutlet],
  templateUrl: './shell.html',
  styleUrl: './shell.css',
})
export class Shell {}
