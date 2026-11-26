import { Injectable } from '@angular/core';
import { BehaviorSubject, Observable } from 'rxjs';

export interface QueryHistory {
  id: string;
  query: string;
  timestamp: string;
  subgraph: 'catalog' | 'reviews';
  result?: string;
  latency?: number;
}

@Injectable({
  providedIn: 'root',
})
export class HistoryService {
  private static readonly STORAGE_KEY = 'streamflix_query_history';
  private static readonly MAX_QUERIES = 50;

  private history$ = new BehaviorSubject<QueryHistory[]>(this.loadHistory());

  getHistory(): Observable<QueryHistory[]> {
    return this.history$.asObservable();
  }

  addQuery(query: string, subgraph: 'catalog' | 'reviews', result?: string, latency?: number): void {
    const history = this.history$.value;
    history.unshift({
      id: crypto.randomUUID(),
      query,
      timestamp: new Date().toISOString(),
      subgraph,
      result: result?.substring(0, 500),
      latency,
    });

    if (history.length > HistoryService.MAX_QUERIES) {
      history.pop();
    }

    this.saveHistory(history);
    this.history$.next(history);
  }

  removeQuery(id: string): void {
    const history = this.history$.value.filter((h) => h.id !== id);
    this.saveHistory(history);
    this.history$.next(history);
  }

  clearHistory(): void {
    this.saveHistory([]);
    this.history$.next([]);
  }

  private loadHistory(): QueryHistory[] {
    try {
      const json = localStorage.getItem(HistoryService.STORAGE_KEY);
      return json ? JSON.parse(json) : [];
    } catch {
      return [];
    }
  }

  private saveHistory(history: QueryHistory[]): void {
    localStorage.setItem(HistoryService.STORAGE_KEY, JSON.stringify(history));
  }
}
