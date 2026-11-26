import { Routes } from '@angular/router';
import { SchemasComponent } from './schemas/schemas.component';
import { QueryBuilderComponent } from './query-builder/query-builder.component';
import { HistoryComponent } from './history/history.component';

export const routes: Routes = [
  { path: '', redirectTo: '/schemas', pathMatch: 'full' },
  { path: 'schemas', component: SchemasComponent },
  { path: 'query-builder', component: QueryBuilderComponent },
  { path: 'history', component: HistoryComponent },
];
