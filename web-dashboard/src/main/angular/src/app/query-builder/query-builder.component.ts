import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { JsonPipe } from '@angular/common';
import { EXAMPLES, QueryExample } from '../examples';
import { toView } from '../response-view';
import { SERVICE_NAME } from '../schema-utils';
import { GraphQLService, SubgraphName } from '../services/graphql.service';
import { HistoryService } from '../services/history.service';
import { WorkspaceService } from '../services/workspace.service';

@Component({
  selector: 'app-query-builder',
  imports: [JsonPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './query-builder.component.html',
})
export class QueryBuilderComponent {
  private readonly api = inject(GraphQLService);
  private readonly history = inject(HistoryService);
  readonly workspace = inject(WorkspaceService);

  readonly serviceName = SERVICE_NAME;
  readonly subgraphs: SubgraphName[] = ['catalog', 'reviews'];
  readonly groups = this.subgraphs.map((subgraph) => ({
    subgraph,
    examples: EXAMPLES.filter((example) => example.subgraph === subgraph),
  }));
  readonly running = signal(false);
  readonly example = computed(() => EXAMPLES.find((example) => example.id === this.workspace.exampleId()) ?? null);
  readonly view = computed(() => {
    const outcome = this.workspace.outcome();
    return outcome ? toView(outcome) : null;
  });

  useExample(example: QueryExample): void {
    this.workspace.open(example.query, example.subgraph, example.id);
  }

  setSubgraph(subgraph: SubgraphName): void {
    this.workspace.subgraph.set(subgraph);
    this.workspace.exampleId.set(null);
  }

  onInput(event: Event): void {
    this.workspace.query.set((event.target as HTMLTextAreaElement).value);
  }

  runFromKeyboard(event: Event): void {
    event.preventDefault();
    this.run();
  }

  clear(): void {
    this.workspace.open('', this.workspace.subgraph());
  }

  run(): void {
    const query = this.workspace.query().trim();
    if (!query || this.running()) {
      return;
    }
    const subgraph = this.workspace.subgraph();
    this.running.set(true);
    this.api.execute(query, subgraph).subscribe((outcome) => {
      this.running.set(false);
      this.workspace.outcome.set(outcome);
      this.history.record({
        query,
        subgraph,
        outcome: toView(outcome).outcome,
        totalMs: outcome.totalMs,
        preview: outcome.kind === 'falha' ? outcome.message : JSON.stringify(outcome.result.body, null, 2),
      });
    });
  }
}
