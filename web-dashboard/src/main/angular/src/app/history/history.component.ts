import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { HistoryService, QueryHistory } from '../services/history.service';

@Component({
  selector: 'app-history',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="space-y-6">
      <div class="flex justify-between items-center">
        <h1 class="text-3xl font-bold">Histórico de Queries</h1>
        <button
          (click)="clearHistory()"
          class="px-4 py-2 bg-red-600 text-white rounded hover:bg-red-700"
        >
          Limpar Tudo
        </button>
      </div>

      <div class="bg-white dark:bg-gray-800 rounded shadow">
        <div *ngIf="(history$ | async)?.length === 0; else hasHistory" class="p-6 text-center text-gray-500">
          Nenhuma query executada ainda.
        </div>

        <ng-template #hasHistory>
          <div *ngFor="let item of history$ | async" class="border-b dark:border-gray-700 p-4 hover:bg-gray-50 dark:hover:bg-gray-700">
            <div class="flex justify-between items-start mb-2">
              <span class="text-xs bg-blue-100 dark:bg-blue-900 text-blue-800 dark:text-blue-200 px-2 py-1 rounded">
                {{ item.subgraph }}
              </span>
              <span class="text-xs text-gray-500">{{ item.timestamp | date: 'short' }} - {{ item.latency }}ms</span>
            </div>
            <pre class="font-mono text-sm bg-gray-100 dark:bg-gray-700 p-3 rounded overflow-auto">{{ item.query }}</pre>
            <div *ngIf="item.result" class="mt-2">
              <p class="text-xs font-semibold mb-1">Resultado (primeiros 500 chars):</p>
              <pre class="font-mono text-xs bg-gray-100 dark:bg-gray-700 p-2 rounded">{{ item.result }}</pre>
            </div>
            <button
              (click)="deleteQuery(item.id)"
              class="mt-2 text-xs text-red-600 hover:text-red-800 dark:text-red-400 dark:hover:text-red-300"
            >
              Remover
            </button>
          </div>
        </ng-template>
      </div>
    </div>
  `,
})
export class HistoryComponent implements OnInit {
  history$ = this.historyService.getHistory();

  constructor(private historyService: HistoryService) {}

  ngOnInit() {}

  deleteQuery(id: string) {
    this.historyService.removeQuery(id);
  }

  clearHistory() {
    if (confirm('Tem certeza que deseja limpar todo o histórico?')) {
      this.historyService.clearHistory();
    }
  }
}
