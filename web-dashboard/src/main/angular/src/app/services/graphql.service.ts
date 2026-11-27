import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { BehaviorSubject, Observable, defer, of } from 'rxjs';
import { catchError, map, shareReplay, startWith, switchMap } from 'rxjs/operators';

export type SubgraphName = 'catalog' | 'reviews';
export type SubgraphStatus = 'OK' | 'INTROSPECCAO_DESATIVADA' | 'INDISPONIVEL' | 'ERRO';

export interface TypeRef {
  kind: string;
  name: string | null;
  ofType: TypeRef | null;
}

export interface InputValue {
  name: string;
  description: string | null;
  defaultValue: string | null;
  type: TypeRef;
}

export interface SchemaField {
  name: string;
  description: string | null;
  args: InputValue[];
  type: TypeRef;
}

export interface SchemaType {
  kind: string;
  name: string;
  description: string | null;
  fields: SchemaField[] | null;
  inputFields: InputValue[] | null;
  enumValues: { name: string; description: string | null }[] | null;
  possibleTypes: { name: string }[] | null;
}

/** Introspecção de um subgrafo, como devolvida por GET /api/graphql/introspect. */
export interface SubgraphSchema {
  name: SubgraphName;
  url: string;
  status: SubgraphStatus;
  message: string | null;
  queryType: string | null;
  types: SchemaType[] | null;
}

export interface Introspection {
  introspectionQuery: string;
  subgraphs: SubgraphSchema[];
}

export type IntrospectionState =
  | { state: 'carregando' }
  | { state: 'pronto'; data: Introspection }
  | { state: 'falha'; message: string };

export const LOADING: IntrospectionState = { state: 'carregando' };

const OUTDATED_BACKEND =
  'O backend do dashboard respondeu num formato antigo. Reinicie o ./gradlew :web-dashboard:bootRun para carregar a versão atual.';

export interface GraphQLError {
  message: string;
  path?: (string | number)[];
  locations?: { line: number; column: number }[];
  extensions?: Record<string, unknown>;
}

/** Resposta de POST /api/graphql/execute: o corpo GraphQL do subgrafo, o status HTTP e o tempo gasto nele. */
export interface ExecutionResult {
  subgraph: SubgraphName;
  url: string;
  httpStatus: number;
  durationMs: number;
  body: { data?: unknown; errors?: GraphQLError[] } | null;
}

export type ExecutionOutcome =
  | { kind: 'resposta'; result: ExecutionResult; totalMs: number }
  | { kind: 'falha'; message: string; totalMs: number };

@Injectable({ providedIn: 'root' })
export class GraphQLService {
  private readonly http = inject(HttpClient);
  private readonly reload$ = new BehaviorSubject<void>(undefined);

  /** Compartilhado pelo cabeçalho e pela aba Esquemas: uma chamada por carga ou recarga. */
  readonly introspection$: Observable<IntrospectionState> = this.reload$.pipe(
    switchMap(() =>
      this.http.get<Introspection>('/api/graphql/introspect').pipe(
        map((data): IntrospectionState =>
          // O ng serve recarrega o front sozinho; o backend só muda quando o bootRun é reiniciado.
          Array.isArray(data?.subgraphs)
            ? { state: 'pronto', data }
            : { state: 'falha', message: OUTDATED_BACKEND },
        ),
        catchError((error: HttpErrorResponse) => of<IntrospectionState>({ state: 'falha', message: describeError(error) })),
        startWith(LOADING),
      ),
    ),
    shareReplay(1),
  );

  reload(): void {
    this.reload$.next();
  }

  execute(query: string, subgraph: SubgraphName): Observable<ExecutionOutcome> {
    return defer(() => {
      const started = performance.now();
      const elapsed = () => Math.round(performance.now() - started);
      return this.http.post<ExecutionResult>('/api/graphql/execute', { query, subgraph }).pipe(
        map((result): ExecutionOutcome => ({ kind: 'resposta', result, totalMs: elapsed() })),
        catchError((error: HttpErrorResponse) =>
          of<ExecutionOutcome>({ kind: 'falha', message: describeError(error), totalMs: elapsed() }),
        ),
      );
    });
  }
}

function describeError(error: HttpErrorResponse): string {
  const body: unknown = error.error;
  if (typeof body === 'object' && body !== null && 'error' in body && typeof body.error === 'string') {
    return body.error;
  }
  if (error.status === 0 || error.status === 502 || error.status === 503 || error.status === 504) {
    return 'O backend do dashboard (porta 8083) não respondeu. Confira se o ./gradlew :web-dashboard:bootRun está rodando.';
  }
  return `O backend do dashboard respondeu HTTP ${error.status}.`;
}
