import { Injectable, signal } from '@angular/core';
import { EXAMPLES } from '../examples';
import { ExecutionOutcome, SubgraphName } from './graphql.service';

/** Estado do Query Builder que sobrevive à troca de abas: consulta, subgrafo e última resposta. */
@Injectable({ providedIn: 'root' })
export class WorkspaceService {
  readonly exampleId = signal<string | null>(EXAMPLES[0].id);
  readonly query = signal(EXAMPLES[0].query);
  readonly subgraph = signal<SubgraphName>(EXAMPLES[0].subgraph);
  readonly outcome = signal<ExecutionOutcome | null>(null);

  open(query: string, subgraph: SubgraphName, exampleId: string | null = null): void {
    this.exampleId.set(exampleId);
    this.query.set(query);
    this.subgraph.set(subgraph);
    this.outcome.set(null);
  }
}
