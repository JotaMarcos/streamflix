import { Routes } from '@angular/router';
import { SchemasComponent } from './schemas/schemas.component';

// Esquemas é a aba de entrada e vai no bundle inicial. As outras abas viram arquivos próprios, baixados depois
// da primeira tela (pré-carregamento no main.ts): o primeiro carregamento fica menor sem atrasar a troca de aba.
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'schemas' },
  { path: 'schemas', component: SchemasComponent, title: 'Esquemas · StreamFlix Explorer' },
  {
    path: 'query-builder',
    loadComponent: () => import('./query-builder/query-builder.component').then((m) => m.QueryBuilderComponent),
    title: 'Query Builder · StreamFlix Explorer',
  },
  {
    path: 'history',
    loadComponent: () => import('./history/history.component').then((m) => m.HistoryComponent),
    title: 'Histórico · StreamFlix Explorer',
  },
  { path: '**', redirectTo: 'schemas' },
];
