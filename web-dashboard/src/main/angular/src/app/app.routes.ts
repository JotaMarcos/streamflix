import { Routes } from '@angular/router';
import { HistoryComponent } from './history/history.component';
import { QueryBuilderComponent } from './query-builder/query-builder.component';
import { SchemasComponent } from './schemas/schemas.component';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'schemas' },
  { path: 'schemas', component: SchemasComponent, title: 'Esquemas · StreamFlix Explorer' },
  { path: 'query-builder', component: QueryBuilderComponent, title: 'Query Builder · StreamFlix Explorer' },
  { path: 'history', component: HistoryComponent, title: 'Histórico · StreamFlix Explorer' },
  { path: '**', redirectTo: 'schemas' },
];
