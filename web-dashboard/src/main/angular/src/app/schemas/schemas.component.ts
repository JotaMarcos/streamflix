import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { GraphQLService } from '../services/graphql.service';

@Component({
  selector: 'app-schemas',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="space-y-6">
      <h1 class="text-3xl font-bold">Schemas GraphQL</h1>

      <div class="bg-white dark:bg-gray-800 rounded shadow p-6">
        <h2 class="text-xl font-semibold mb-4">Tipos Disponíveis</h2>
        <div *ngIf="types.length > 0; else loading" class="space-y-4">
          <div *ngFor="let type of types" class="border dark:border-gray-700 p-4 rounded">
            <h3 class="font-mono font-bold text-blue-600 dark:text-blue-400">{{ type.name }}</h3>
            <p class="text-sm text-gray-600 dark:text-gray-300">{{ type.description }}</p>
            <div *ngIf="type.fields && type.fields.length > 0" class="mt-2">
              <p class="text-xs font-semibold uppercase">Campos:</p>
              <ul class="text-sm space-y-1">
                <li *ngFor="let field of type.fields">
                  <span class="font-mono">{{ field.name }}</span>: {{ field.type.name || field.type.kind }}
                </li>
              </ul>
            </div>
          </div>
        </div>
        <ng-template #loading>
          <p class="text-gray-500">Carregando schema...</p>
        </ng-template>
      </div>
    </div>
  `,
})
export class SchemasComponent implements OnInit {
  schema$: any;
  types: any[] = [];

  constructor(private graphQLService: GraphQLService) {}

  ngOnInit() {
    this.schema$ = this.graphQLService.getSchema();
    this.schema$.subscribe((schema: any) => {
      this.types = schema?.types || [];
    });
  }
}
