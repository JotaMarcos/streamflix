import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, RouterOutlet],
  template: `
    <div class="min-h-screen bg-gray-50 dark:bg-gray-900">
      <nav class="bg-white dark:bg-gray-800 shadow">
        <div class="max-w-7xl mx-auto px-4 py-4 flex gap-4">
          <a routerLink="/schemas" class="px-4 py-2 rounded hover:bg-gray-200 dark:hover:bg-gray-700">
            Schemas
          </a>
          <a routerLink="/query-builder" class="px-4 py-2 rounded hover:bg-gray-200 dark:hover:bg-gray-700">
            Query Builder
          </a>
          <a routerLink="/history" class="px-4 py-2 rounded hover:bg-gray-200 dark:hover:bg-gray-700">
            Histórico
          </a>
        </div>
      </nav>
      <main class="max-w-7xl mx-auto px-4 py-8">
        <router-outlet></router-outlet>
      </main>
    </div>
  `,
})
export class AppComponent {
  title = 'StreamFlix Explorer';
}
