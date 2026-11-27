import type { ExecutionOutcome, GraphQLError } from './services/graphql.service';

export type Outcome = 'sucesso' | 'parcial' | 'erro';

export const OUTCOME_LABEL: Record<Outcome, string> = {
  sucesso: 'Sucesso',
  parcial: 'Dados com erros',
  erro: 'Erro',
};

export interface ErrorView {
  message: string;
  details: string;
}

/** O que a aba Query Builder mostra de uma execução, já classificada. */
export interface ResponseView {
  outcome: Outcome;
  title: string;
  httpStatus: number | null;
  durationMs: number | null;
  totalMs: number;
  url: string | null;
  failure: string | null;
  errors: ErrorView[];
  hasData: boolean;
  data: unknown;
  sdl: string | null;
  raw: unknown;
}

/** No GraphQL, errors com HTTP 200 ainda é erro, e data junto de errors é um resultado parcial. */
export function toView(outcome: ExecutionOutcome): ResponseView {
  if (outcome.kind === 'falha') {
    return {
      outcome: 'erro',
      title: 'Falha na chamada',
      httpStatus: null,
      durationMs: null,
      totalMs: outcome.totalMs,
      url: null,
      failure: outcome.message,
      errors: [],
      hasData: false,
      data: undefined,
      sdl: null,
      raw: undefined,
    };
  }
  const { result } = outcome;
  const errors = (result.body?.errors ?? []).map(toErrorView);
  const data = result.body?.data;
  const hasData = data !== undefined && data !== null;
  const kind: Outcome =
    result.httpStatus >= 400 || (errors.length > 0 && !hasData) ? 'erro' : errors.length > 0 ? 'parcial' : 'sucesso';
  return {
    outcome: kind,
    title: OUTCOME_LABEL[kind],
    httpStatus: result.httpStatus,
    durationMs: result.durationMs,
    totalMs: outcome.totalMs,
    url: result.url,
    failure: null,
    errors,
    hasData,
    data,
    sdl: sdlOf(data),
    raw: result.body,
  };
}

function toErrorView(error: GraphQLError): ErrorView {
  const details: string[] = [];
  const kind = error.extensions?.['classification'] ?? error.extensions?.['errorType'];
  if (typeof kind === 'string') {
    details.push(kind);
  }
  if (error.path?.length) {
    details.push(`caminho ${error.path.join('.')}`);
  }
  const location = error.locations?.[0];
  if (location) {
    details.push(`linha ${location.line}, coluna ${location.column}`);
  }
  return { message: error.message, details: details.join(' · ') };
}

/** O SDL chega como uma string com quebras de linha; mostrado como texto, fica legível. */
function sdlOf(data: unknown): string | null {
  const sdl = (data as { _service?: { sdl?: unknown } } | null | undefined)?._service?.sdl;
  return typeof sdl === 'string' ? sdl : null;
}
