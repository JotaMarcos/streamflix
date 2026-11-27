import { SubgraphName } from './services/graphql.service';

export interface QueryExample {
  id: string;
  subgraph: SubgraphName;
  title: string;
  /** O que o exemplo demonstra; aparece acima do editor. */
  lesson: string;
  query: string;
}

export const EXAMPLES: QueryExample[] = [
  {
    id: 'catalogo',
    subgraph: 'catalog',
    title: 'Listar o catálogo',
    lesson: 'Consulta simples ao catalog-dgs, o dono dos dados básicos de cada título.',
    query: `query Catalogo {
  shows {
    id
    title
    genre
    releaseYear
  }
}`,
  },
  {
    id: 'genero',
    subgraph: 'catalog',
    title: 'Filtrar por gênero',
    lesson: 'Argumento opcional. O valor passa por InputRules.optionalText antes de chegar ao repositório.',
    query: `query PorGenero {
  shows(genre: "Drama") {
    id
    title
    genre
  }
}`,
  },
  {
    id: 'titulo',
    subgraph: 'catalog',
    title: 'Buscar um título pelo id',
    lesson: 'Argumento obrigatório (ID!). Os ids do catálogo seguem o padrão s1, s2, s3...',
    query: `query Titulo {
  show(id: "s2") {
    id
    title
    genre
    releaseYear
  }
}`,
  },
  {
    id: 'entrada-invalida',
    subgraph: 'catalog',
    title: 'Id fora do padrão',
    lesson:
      'Validação por lista de permissão: "abc" não segue o padrão de id, então o campo volta nulo e o erro diz o motivo, sem expor detalhes internos.',
    query: `query EntradaInvalida {
  show(id: "abc") {
    id
    title
  }
}`,
  },
  {
    id: 'campo-inexistente',
    subgraph: 'catalog',
    title: 'Campo que não existe',
    lesson: 'O GraphQL valida a consulta contra o schema antes de executar qualquer código: nada chega aos data fetchers.',
    query: `query CampoInexistente {
  shows {
    id
    titulo
  }
}`,
  },
  {
    id: 'profundidade',
    subgraph: 'catalog',
    title: 'Consulta profunda demais',
    lesson: 'Guardrail do platform-starter: consultas com mais de 10 níveis são recusadas antes da execução.',
    query: `query MuitoProfunda {
  __schema {
    types {
      fields {
        type {
          ofType {
            ofType {
              ofType {
                ofType {
                  ofType {
                    ofType {
                      name
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}`,
  },
  {
    id: 'sdl',
    subgraph: 'catalog',
    title: 'SDL do subgrafo',
    lesson:
      'Campo _service da federação. É por ele que o Rover lê o schema, com diretivas como @key, para compor o supergrafo.',
    query: `query Sdl {
  _service {
    sdl
  }
}`,
  },
  {
    id: 'resenhas',
    subgraph: 'reviews',
    title: 'Resenhas recentes',
    lesson: 'Consulta própria do reviews-dgs. O argumento limit vale 5 por padrão e aceita de 1 a 20; aqui pedimos 3.',
    query: `query Resenhas {
  latestReviews(limit: 3) {
    showId
    author
    stars
    comment
  }
}`,
  },
  {
    id: 'entidade',
    subgraph: 'reviews',
    title: 'Show visto pelo reviews',
    lesson:
      'É assim que o gateway pede ao reviews-dgs os campos que ele acrescenta ao Show. A nota vem do ratings-grpc; se ele estiver fora do ar, rating volta nulo em vez de derrubar a consulta.',
    query: `query EntidadeShow {
  _entities(representations: [{ __typename: "Show", id: "s1" }]) {
    ... on Show {
      id
      rating {
        average
        votes
      }
      reviews {
        author
        stars
      }
    }
  }
}`,
  },
];
