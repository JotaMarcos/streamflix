// Regras do histórico: ordem, limite de 50 execuções, corte da prévia e leitura tolerante do localStorage.
import assert from 'node:assert/strict';
import { describe, test } from 'node:test';
import { HISTORY_LIMIT, PREVIEW_LENGTH, addEntry, parseHistory } from '../../main/angular/src/app/history-model.ts';

const draft = (query = 'query { shows { id } }') => ({
  query,
  subgraph: 'catalog',
  outcome: 'sucesso',
  totalMs: 20,
  preview: '{ "data": {} }',
});

describe('addEntry', () => {
  test('coloca a execução mais recente primeiro', () => {
    const first = addEntry([], draft('primeira'), 'a', '2026-11-27T10:00:00Z');
    const second = addEntry(first, draft('segunda'), 'b', '2026-11-27T10:01:00Z');

    assert.deepEqual(
      second.map((entry) => entry.id),
      ['b', 'a'],
    );
  });

  test(`guarda no máximo ${HISTORY_LIMIT} execuções e descarta a mais antiga`, () => {
    let entries = [];
    for (let index = 0; index <= HISTORY_LIMIT; index++) {
      entries = addEntry(entries, draft(), `id-${index}`, '2026-11-27T10:00:00Z');
    }

    assert.equal(entries.length, HISTORY_LIMIT);
    assert.equal(entries[0].id, `id-${HISTORY_LIMIT}`);
    assert.equal(entries.some((entry) => entry.id === 'id-0'), false);
  });

  test('corta a prévia longa e indica o corte', () => {
    const entry = addEntry([], { ...draft(), preview: 'x'.repeat(PREVIEW_LENGTH + 10) }, 'a', '2026-11-27T10:00:00Z')[0];

    assert.equal(entry.preview, `${'x'.repeat(PREVIEW_LENGTH)}\n…`);
  });
});

describe('parseHistory', () => {
  test('começa vazio sem nada salvo ou com conteúdo corrompido', () => {
    assert.deepEqual(parseHistory(null), []);
    assert.deepEqual(parseHistory('isto não é JSON'), []);
    assert.deepEqual(parseHistory('{"query":"solto"}'), []);
  });

  test('descarta itens gravados por versões antigas e mantém os válidos', () => {
    const valid = { ...draft(), id: 'a', timestamp: '2026-11-27T10:00:00Z' };
    const legacy = { id: 'b', query: 'query { shows { id } }', subgraph: 'catalog', latency: 10 };

    assert.deepEqual(parseHistory(JSON.stringify([valid, legacy, null])), [valid]);
  });
});
