import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Router, RouterLink } from '@angular/router';
import { HISTORY_LIMIT, HistoryEntry } from '../history-model';
import { OUTCOME_LABEL } from '../response-view';
import { SERVICE_NAME } from '../schema-utils';
import { HistoryService } from '../services/history.service';
import { WorkspaceService } from '../services/workspace.service';

@Component({
  selector: 'app-history',
  imports: [DatePipe, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './history.component.html',
})
export class HistoryComponent {
  private readonly history = inject(HistoryService);
  private readonly workspace = inject(WorkspaceService);
  private readonly router = inject(Router);

  readonly entries = this.history.entries;
  readonly limit = HISTORY_LIMIT;
  readonly serviceName = SERVICE_NAME;
  readonly outcomeLabel = OUTCOME_LABEL;

  title(entry: HistoryEntry): string {
    const firstLine = entry.query.split('\n').find((line) => line.trim().length > 0) ?? '';
    return firstLine.replace(/\s*\{\s*$/, '').trim();
  }

  reopen(entry: HistoryEntry): void {
    this.workspace.open(entry.query, entry.subgraph);
    void this.router.navigate(['/query-builder']);
  }

  remove(entry: HistoryEntry): void {
    this.history.remove(entry.id);
  }

  clear(): void {
    if (confirm('Apagar todo o histórico deste navegador?')) {
      this.history.clear();
    }
  }
}
