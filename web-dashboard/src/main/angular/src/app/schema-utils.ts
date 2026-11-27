import type { InputValue, SchemaField, SchemaType, SubgraphName, SubgraphStatus, TypeRef } from './services/graphql.service';

export const SERVICE_NAME: Record<SubgraphName, string> = {
  catalog: 'catalog-dgs',
  reviews: 'reviews-dgs',
};

export const STATUS_LABEL: Record<SubgraphStatus, string> = {
  OK: 'no ar',
  INTROSPECCAO_DESATIVADA: 'introspecção desligada',
  INDISPONIVEL: 'fora do ar',
  ERRO: 'erro',
};

/** Sobe os serviços com o perfil dev, que religa a introspecção e o GraphiQL. */
export const START_COMMAND = 'SPRING_PROFILES_ACTIVE=dev bash scripts/subir-servicos.sh';

const KIND_LABEL: Partial<Record<string, string>> = {
  OBJECT: 'objeto',
  SCALAR: 'escalar',
  ENUM: 'enumeração',
  UNION: 'união',
  INPUT_OBJECT: 'entrada',
  INTERFACE: 'interface',
};

export function kindLabel(kind: string): string {
  return KIND_LABEL[kind] ?? kind.toLowerCase();
}

// Escalares nativos do GraphQL e os enums de erro que o próprio DGS acrescenta ao schema.
const FRAMEWORK_TYPES = new Set(['String', 'Int', 'Float', 'Boolean', 'ID', 'ErrorDetail', 'ErrorType']);

/** Tipos da linguagem, do DGS e da federação: escondidos por padrão para destacar o schema do laboratório. */
export function isInternalType(name: string): boolean {
  return (
    name.startsWith('_') || name.startsWith('link__') || name.startsWith('federation__') || FRAMEWORK_TYPES.has(name)
  );
}

/** Notação do SDL: NON_NULL vira "!" e LIST vira colchetes, como em [Review!]!. */
export function typeLabel(ref: TypeRef): string {
  if (ref.kind === 'NON_NULL' && ref.ofType) {
    return `${typeLabel(ref.ofType)}!`;
  }
  if (ref.kind === 'LIST' && ref.ofType) {
    return `[${typeLabel(ref.ofType)}]`;
  }
  return ref.name ?? '?';
}

export function namedType(ref: TypeRef): string {
  return ref.ofType ? namedType(ref.ofType) : (ref.name ?? '');
}

const PLACEHOLDER: Partial<Record<string, string>> = {
  ID: '"s1"',
  String: '"texto"',
  Int: '3',
  Float: '1.5',
  Boolean: 'true',
};

const isRequired = (arg: InputValue) => arg.type.kind === 'NON_NULL' && arg.defaultValue === null;

/** Consulta de partida para um campo de Query: preenche os argumentos obrigatórios e pede os campos escalares. */
export function buildQuery(field: SchemaField, types: SchemaType[]): string {
  const args = field.args.filter(isRequired).map((arg) => `${arg.name}: ${PLACEHOLDER[namedType(arg.type)] ?? '""'}`);
  const call = args.length ? `${field.name}(${args.join(', ')})` : field.name;
  const selection = selectionOf(namedType(field.type), types, 1);
  const body = selection.length ? [`  ${call} {`, ...selection.map((line) => `    ${line}`), '  }'] : [`  ${call}`];
  const operation = `Testar${field.name.charAt(0).toUpperCase()}${field.name.slice(1)}`;
  return [`query ${operation} {`, ...body, '}'].join('\n');
}

function selectionOf(typeName: string, types: SchemaType[], depth: number): string[] {
  const lines: string[] = [];
  for (const field of types.find((type) => type.name === typeName)?.fields ?? []) {
    if (field.args.some(isRequired)) {
      continue;
    }
    const target = types.find((type) => type.name === namedType(field.type));
    if (!target || target.kind === 'SCALAR' || target.kind === 'ENUM') {
      lines.push(field.name);
    } else if (depth > 0 && target.kind === 'OBJECT') {
      const inner = selectionOf(target.name, types, depth - 1);
      if (inner.length) {
        lines.push(`${field.name} {`, ...inner.map((line) => `  ${line}`), '}');
      }
    }
  }
  return lines;
}
