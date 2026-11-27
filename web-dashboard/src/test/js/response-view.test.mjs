// Classificação das respostas no Query Builder: o que conta como sucesso, resultado parcial ou erro.
import assert from 'node:assert/strict';
import { describe, test } from 'node:test';
import { toView } from '../../main/angular/src/app/response-view.ts';

const answer = (body, httpStatus = 200) => ({
  kind: 'resposta',
  totalMs: 30,
  result: { subgraph: 'catalog', url: 'http://localhost:8081/graphql', httpStatus, durationMs: 12, body },
});

describe('toView', () => {
  test('data sem errors é sucesso', () => {
    const view = toView(answer({ data: { shows: [] } }));

    assert.equal(view.outcome, 'sucesso');
    assert.equal(view.title, 'Sucesso');
    assert.equal(view.hasData, true);
    assert.deepEqual(view.errors, []);
    assert.equal(view.durationMs, 12);
    assert.equal(view.totalMs, 30);
  });

  test('data junto de errors é resultado parcial, com tipo, caminho e posição do erro', () => {
    const view = toView(
      answer({
        data: { show: null },
        errors: [
          {
            message: 'id deve seguir o formato s<número>, por exemplo s1.',
            path: ['show'],
            locations: [{ line: 2, column: 3 }],
            extensions: { errorType: 'BAD_REQUEST' },
          },
        ],
      }),
    );

    assert.equal(view.outcome, 'parcial');
    assert.equal(view.errors[0].details, 'BAD_REQUEST · caminho show · linha 2, coluna 3');
  });

  test('errors sem data é erro, mesmo com HTTP 200', () => {
    const view = toView(answer({ errors: [{ message: 'Validation error', extensions: { classification: 'ValidationError' } }] }));

    assert.equal(view.outcome, 'erro');
    assert.equal(view.httpStatus, 200);
    assert.equal(view.errors[0].details, 'ValidationError');
  });

  test('status HTTP de erro é erro, mesmo sem corpo', () => {
    assert.equal(toView(answer(null, 500)).outcome, 'erro');
  });

  test('falha na chamada ao backend vira erro com a mensagem para o usuário', () => {
    const view = toView({ kind: 'falha', message: 'O backend do dashboard (porta 8083) não respondeu.', totalMs: 4 });

    assert.equal(view.outcome, 'erro');
    assert.equal(view.title, 'Falha na chamada');
    assert.equal(view.failure, 'O backend do dashboard (porta 8083) não respondeu.');
    assert.equal(view.raw, undefined);
  });

  test('o SDL da federação sai como texto legível', () => {
    const sdl = 'type Query {\n  shows: [Show!]!\n}';

    assert.equal(toView(answer({ data: { _service: { sdl } } })).sdl, sdl);
    assert.equal(toView(answer({ data: { shows: [] } })).sdl, null);
  });
});
