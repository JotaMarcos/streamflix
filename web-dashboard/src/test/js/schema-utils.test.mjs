// Regras puras da aba Esquemas: notação dos tipos, tipos internos e a consulta de "Montar consulta".
import assert from 'node:assert/strict';
import { describe, test } from 'node:test';
import { buildQuery, isInternalType, namedType, typeLabel } from '../../main/angular/src/app/schema-utils.ts';

const scalar = (name) => ({ kind: 'SCALAR', name, ofType: null });
const object = (name) => ({ kind: 'OBJECT', name, ofType: null });
const nonNull = (ofType) => ({ kind: 'NON_NULL', name: null, ofType });
const list = (ofType) => ({ kind: 'LIST', name: null, ofType });
const arg = (name, type, defaultValue = null) => ({ name, description: null, defaultValue, type });
const field = (name, type, args = []) => ({ name, description: null, args, type });

const types = [
  { kind: 'OBJECT', name: 'Show', fields: [field('id', nonNull(scalar('ID'))), field('title', nonNull(scalar('String'))), field('reviews', nonNull(list(nonNull(object('Review')))))] },
  { kind: 'OBJECT', name: 'Review', fields: [field('stars', nonNull(scalar('Int'))), field('author', object('Author'))] },
  { kind: 'OBJECT', name: 'Author', fields: [field('name', scalar('String'))] },
  { kind: 'SCALAR', name: 'ID' },
  { kind: 'SCALAR', name: 'String' },
  { kind: 'SCALAR', name: 'Int' },
];

describe('typeLabel e namedType', () => {
  test('escreve os modificadores como no SDL', () => {
    assert.equal(typeLabel(nonNull(list(nonNull(object('Review'))))), '[Review!]!');
    assert.equal(typeLabel(object('Rating')), 'Rating');
  });

  test('chega ao tipo nomeado por baixo dos modificadores', () => {
    assert.equal(namedType(nonNull(list(nonNull(object('Review'))))), 'Review');
  });
});

describe('isInternalType', () => {
  test('esconde tipos da linguagem, do DGS e da federação', () => {
    for (const name of ['__Schema', '_Service', '_Any', 'link__Import', 'federation__FieldSet', 'String', 'ErrorType']) {
      assert.equal(isInternalType(name), true, name);
    }
  });

  test('mantém os tipos do laboratório', () => {
    for (const name of ['Query', 'Show', 'Review', 'Rating']) {
      assert.equal(isInternalType(name), false, name);
    }
  });
});

describe('buildQuery', () => {
  test('preenche o argumento obrigatório e pede um nível de objetos aninhados', () => {
    const query = buildQuery(field('show', object('Show'), [arg('id', nonNull(scalar('ID')))]), types);

    assert.equal(
      query,
      [
        'query TestarShow {',
        '  show(id: "s1") {',
        '    id',
        '    title',
        '    reviews {',
        '      stars',
        '    }',
        '  }',
        '}',
      ].join('\n'),
    );
  });

  test('não inventa valor para argumento opcional ou com padrão', () => {
    const query = buildQuery(
      field('shows', nonNull(list(nonNull(object('Show')))), [arg('genre', scalar('String')), arg('limit', nonNull(scalar('Int')), '5')]),
      types,
    );

    assert.match(query, /^ {2}shows \{$/m);
  });

  test('campo escalar fica sem bloco de seleção', () => {
    assert.equal(buildQuery(field('version', scalar('String')), types), 'query TestarVersion {\n  version\n}');
  });
});
