import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { GraphQLService } from '../services/graphql.service';
import { HistoryService } from '../services/history.service';

@Component({
  selector: 'app-query-builder',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="space-y-6">
      <h1 class="text-3xl font-bold">Query Builder</h1>

      <div class="grid grid-cols-2 gap-6">
        <!-- Query Editor -->
        <div class="bg-white dark:bg-gray-800 rounded shadow p-6">
          <label class="block text-sm font-semibold mb-2">Query GraphQL</label>
          <textarea
            [(ngModel)]="query"
            class="w-full h-64 font-mono text-sm p-3 border dark:border-gray-700 dark:bg-gray-700 rounded"
            placeholder="query { shows(first: 5) { id title year } }"
          ></textarea>

          <div class="mt-4 flex gap-2">
            <select [(ngModel)]="selectedSubgraph" class="px-4 py-2 border dark:border-gray-700 rounded">
              <option value="catalog">Catalog DGS</option>
              <option value="reviews">Reviews DGS</option>
            </select>
            <button
              (click)="executeQuery()"
              [disabled]="executing"
              class="px-6 py-2 bg-blue-600 text-white rounded hover:bg-blue-700 disabled:bg-gray-500"
            >
              {{ executing ? 'Executando...' : 'Executar' }}
            </button>
          </div>
        </div>

        <!-- Result -->
        <div class="bg-white dark:bg-gray-800 rounded shadow p-6">
          <label class="block text-sm font-semibold mb-2">Resposta ({{ latency }}ms)</label>
          <pre
            class="w-full h-64 font-mono text-sm p-3 border dark:border-gray-700 dark:bg-gray-700 rounded overflow-auto"
          >{{ result ? (result | json) : 'Nenhuma resposta' }}</pre>
        </div>
      </div>
    </div>
  `,
})
export class QueryBuilderComponent {
  query = 'query { shows(first: 5) { id title releaseYear } }';
  selectedSubgraph: 'catalog' | 'reviews' = 'catalog';
  result: any = null;
  executing = false;
  latency = 0;

  constructor(
    private graphQLService: GraphQLService,
    private historyService: HistoryService,
  ) {}

  executeQuery() {
    if (!this.query.trim()) return;

    this.executing = true;
    const startTime = performance.now();

    this.graphQLService.executeQuery(this.query, this.selectedSubgraph).subscribe({
      next: (response) => {
        this.latency = Math.round(performance.now() - startTime);
        this.result = response;
        this.historyService.addQuery(this.query, this.selectedSubgraph, JSON.stringify(response), this.latency);
        this.executing = false;
      },
      error: (error) => {
        this.latency = Math.round(performance.now() - startTime);
        this.result = { error: error.message };
        this.executing = false;
      },
    });
  }
}
