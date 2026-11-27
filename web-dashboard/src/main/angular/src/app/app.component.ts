import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { SERVICE_NAME, STATUS_LABEL } from './schema-utils';
import { GraphQLService, LOADING } from './services/graphql.service';
import { HistoryService } from './services/history.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './app.component.html',
})
export class AppComponent {
  private readonly state = toSignal(inject(GraphQLService).introspection$, { initialValue: LOADING });
  private readonly history = inject(HistoryService);

  readonly serviceName = SERVICE_NAME;
  readonly statusLabel = STATUS_LABEL;
  readonly historyCount = computed(() => this.history.entries().length);
  readonly failure = computed(() => {
    const state = this.state();
    return state.state === 'falha' ? state.message : null;
  });
  readonly subgraphs = computed(() => {
    const state = this.state();
    return state.state === 'pronto' ? state.data.subgraphs : [];
  });

  portOf(url: string): string {
    return new URL(url).port;
  }
}
