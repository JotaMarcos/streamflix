import type { Outcome } from './response-view';
import type { SubgraphName } from './services/graphql.service';

export interface HistoryEntry {
  id: string;
  timestamp: string;
  query: string;
  subgraph: SubgraphName;
  outcome: Outcome;
  totalMs: number;
  /** Início do corpo devolvido, limitado a PREVIEW_LENGTH caracteres. */
  preview: string;
}

export type HistoryDraft = Omit<HistoryEntry, 'id' | 'timestamp'>;

export const HISTORY_LIMIT = 50;
export const PREVIEW_LENGTH = 800;

/** A execução mais recente vem primeiro; acima do limite, a mais antiga sai. */
export function addEntry(entries: HistoryEntry[], draft: HistoryDraft, id: string, timestamp: string): HistoryEntry[] {
  const preview =
    draft.preview.length > PREVIEW_LENGTH ? `${draft.preview.slice(0, PREVIEW_LENGTH)}\n…` : draft.preview;
  return [{ ...draft, preview, id, timestamp }, ...entries].slice(0, HISTORY_LIMIT);
}

/** Lê o que estiver salvo, descartando itens corrompidos ou gravados por versões antigas. */
export function parseHistory(raw: string | null): HistoryEntry[] {
  try {
    const parsed: unknown = JSON.parse(raw ?? '[]');
    return Array.isArray(parsed) ? parsed.filter(isEntry).slice(0, HISTORY_LIMIT) : [];
  } catch {
    return [];
  }
}

function isEntry(value: unknown): value is HistoryEntry {
  const entry = value as Partial<HistoryEntry> | null;
  return (
    typeof entry?.id === 'string' &&
    typeof entry.timestamp === 'string' &&
    typeof entry.query === 'string' &&
    typeof entry.preview === 'string' &&
    typeof entry.totalMs === 'number' &&
    (entry.subgraph === 'catalog' || entry.subgraph === 'reviews') &&
    (entry.outcome === 'sucesso' || entry.outcome === 'parcial' || entry.outcome === 'erro')
  );
}
