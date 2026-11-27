import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import {
  SERVICE_NAME,
  START_COMMAND,
  STATUS_LABEL,
  buildQuery,
  isInternalType,
  kindLabel,
  namedType,
  typeLabel,
} from '../schema-utils';
import {
  GraphQLService,
  LOADING,
  SchemaField,
  SchemaType,
  SubgraphName,
  SubgraphSchema,
  TypeRef,
} from '../services/graphql.service';
import { WorkspaceService } from '../services/workspace.service';

interface TypeSource {
  subgraph: SubgraphName;
  type: SchemaType;
}

/** Um tipo como o gateway o enxerga: o mesmo nome pode vir de mais de um subgrafo. */
interface MergedType {
  name: string;
  kind: string;
  description: string | null;
  internal: boolean;
  root: boolean;
  sources: TypeSource[];
}

type Scope = 'todos' | SubgraphName | 'ambos';

const SCOPES: { value: Scope; label: string }[] = [
  { value: 'todos', label: 'Todos' },
  { value: 'catalog', label: 'catalog' },
  { value: 'reviews', label: 'reviews' },
  { value: 'ambos', label: 'Nos dois' },
];

@Component({
  selector: 'app-schemas',
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './schemas.component.html',
})
export class SchemasComponent {
  private readonly api = inject(GraphQLService);
  private readonly workspace = inject(WorkspaceService);
  private readonly router = inject(Router);
  private readonly state = toSignal(this.api.introspection$, { initialValue: LOADING });
  private readonly selectedName = signal<string | null>(null);

  readonly serviceName = SERVICE_NAME;
  readonly statusLabel = STATUS_LABEL;
  readonly startCommand = START_COMMAND;
  readonly kindLabel = kindLabel;
  readonly typeLabel = typeLabel;

  readonly search = signal('');
  readonly scope = signal<Scope>('todos');
  readonly showInternal = signal(false);

  readonly loading = computed(() => this.state().state === 'carregando');
  readonly data = computed(() => {
    const state = this.state();
    return state.state === 'pronto' ? state.data : null;
  });
  readonly failure = computed(() => {
    const state = this.state();
    return state.state === 'falha' ? state.message : null;
  });
  readonly types = computed(() => mergeTypes(this.data()?.subgraphs ?? []));

  readonly scopes = computed(() => {
    const pool = this.types().filter((type) => this.showInternal() || !type.internal);
    return SCOPES.map((scope) => ({ ...scope, count: pool.filter((type) => inScope(type, scope.value)).length }));
  });

  readonly visible = computed(() => {
    const term = this.search().trim().toLowerCase();
    return this.types().filter(
      (type) =>
        (this.showInternal() || !type.internal) &&
        inScope(type, this.scope()) &&
        (term === '' || type.name.toLowerCase().includes(term)),
    );
  });

  readonly selected = computed(() => {
    const all = this.types();
    return all.find((type) => type.name === this.selectedName()) ?? all.find((type) => type.root) ?? all.at(0) ?? null;
  });

  select(name: string): void {
    this.selectedName.set(name);
  }

  reload(): void {
    this.api.reload();
  }

  onSearch(event: Event): void {
    this.search.set((event.target as HTMLInputElement).value);
  }

  onToggleInternal(event: Event): void {
    this.showInternal.set((event.target as HTMLInputElement).checked);
  }

  isNavigable(ref: TypeRef): boolean {
    const name = namedType(ref);
    return this.types().some((type) => type.name === name && !type.internal);
  }

  goTo(ref: TypeRef): void {
    this.select(namedType(ref));
  }

  argsLabel(field: SchemaField): string {
    return field.args
      .map((arg) => `${arg.name}: ${typeLabel(arg.type)}${arg.defaultValue === null ? '' : ` = ${arg.defaultValue}`}`)
      .join(', ');
  }

  canTry(field: SchemaField): boolean {
    return !field.name.startsWith('_');
  }

  tryField(subgraph: SubgraphName, field: SchemaField): void {
    const types = this.data()?.subgraphs.find((candidate) => candidate.name === subgraph)?.types ?? [];
    this.workspace.open(buildQuery(field, types), subgraph);
    void this.router.navigate(['/query-builder']);
  }

  sharedNote(type: MergedType): string | null {
    if (type.sources.length < 2 || type.internal) {
      return null;
    }
    if (type.root) {
      return 'Cada subgrafo declara as próprias consultas. No gateway (Apollo Router), os campos dos dois aparecem juntos em um único tipo Query.';
    }
    if (type.kind !== 'OBJECT') {
      return null;
    }
    return `${type.name} é uma entidade federada: os dois subgrafos a declaram com a mesma chave (@key). Cada um resolve só os próprios campos, e o gateway junta tudo em um único ${type.name} para quem consulta. A diretiva @key não aparece na introspecção; para vê-la, rode o exemplo "SDL do subgrafo" no Query Builder.`;
  }

  describeField(field: SchemaField): string {
    return field.description ?? FEDERATION_FIELDS[field.name] ?? '';
  }

  initial(subgraph: SubgraphName): string {
    return subgraph.charAt(0).toUpperCase();
  }

  summary(subgraph: SubgraphSchema): string {
    const types = (subgraph.types ?? []).filter((type) => !isInternalType(type.name)).length;
    const root = subgraph.types?.find((type) => type.name === subgraph.queryType);
    const queries = (root?.fields ?? []).filter((field) => !field.name.startsWith('_')).length;
    return `${plural(types, 'tipo próprio', 'tipos próprios')}, ${plural(queries, 'consulta', 'consultas')} em ${subgraph.queryType}.`;
  }
}

const FEDERATION_FIELDS: Partial<Record<string, string>> = {
  _service: 'Campo da federação: devolve o SDL do subgrafo, que o Rover usa para compor o supergrafo.',
  _entities: 'Campo da federação: o gateway pede por aqui as entidades (como Show) a partir da chave.',
};

function plural(count: number, singular: string, pluralForm: string): string {
  return `${count} ${count === 1 ? singular : pluralForm}`;
}

function inScope(type: MergedType, scope: Scope): boolean {
  if (scope === 'todos') {
    return true;
  }
  if (scope === 'ambos') {
    return type.sources.length > 1;
  }
  return type.sources.some((source) => source.subgraph === scope);
}

function mergeTypes(subgraphs: SubgraphSchema[]): MergedType[] {
  const roots = new Set(subgraphs.map((subgraph) => subgraph.queryType));
  const byName = new Map<string, MergedType>();
  for (const subgraph of subgraphs) {
    for (const type of subgraph.types ?? []) {
      let merged = byName.get(type.name);
      if (!merged) {
        merged = {
          name: type.name,
          kind: type.kind,
          description: null,
          internal: isInternalType(type.name),
          root: roots.has(type.name),
          sources: [],
        };
        byName.set(type.name, merged);
      }
      merged.description ??= type.description;
      merged.sources.push({ subgraph: subgraph.name, type });
    }
  }
  const rank = (type: MergedType) => (type.root ? 0 : type.internal ? 2 : 1);
  return [...byName.values()].sort((a, b) => rank(a) - rank(b) || a.name.localeCompare(b.name));
}
