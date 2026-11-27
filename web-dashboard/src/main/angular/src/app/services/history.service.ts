import { Injectable, signal } from '@angular/core';
import { HistoryDraft, HistoryEntry, addEntry, parseHistory } from '../history-model';

const STORAGE_KEY = 'streamflix_query_history';

@Injectable({ providedIn: 'root' })
export class HistoryService {
  private readonly items = signal<HistoryEntry[]>(parseHistory(localStorage.getItem(STORAGE_KEY)));
  readonly entries = this.items.asReadonly();

  record(draft: HistoryDraft): void {
    this.save(addEntry(this.items(), draft, newId(), new Date().toISOString()));
  }

  remove(id: string): void {
    this.save(this.items().filter((entry) => entry.id !== id));
  }

  clear(): void {
    this.save([]);
  }

  private save(entries: HistoryEntry[]): void {
    this.items.set(entries);
    localStorage.setItem(STORAGE_KEY, JSON.stringify(entries));
  }
}

function newId(): string {
  return `${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 8)}`;
}
