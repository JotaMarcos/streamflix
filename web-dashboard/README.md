# Web Dashboard: StreamFlix Explorer

Interface web para explorar e testar os subgrafos `catalog-dgs` e `reviews-dgs`. Como subir e usar está no
[README principal](../README.md#web-dashboard-explorador-graphql); aqui fica o mapa do módulo.

## Como funciona

```
navegador ──> Angular (:4200 com npm start, ou servido pelo próprio backend em :8083)
                 │  /api/graphql/introspect e /api/graphql/execute
                 v
              backend Spring Boot (:8083) ──POST /graphql──> catalog-dgs :8081
                                                         └──> reviews-dgs :8082
```

- O navegador nunca chama os subgrafos: o backend faz a chamada de servidor para servidor, então não há CORS.
- O backend também não registra CORS: o frontend usa URLs relativas, e o proxy do `npm start` usa `changeOrigin`, então
  o backend recebe o `Origin` da porta do dev server. Uma lista de origens recusaria com 403 os POSTs fora da 4200.
- `GET /api/graphql/introspect` devolve, para cada subgrafo, o status (`OK`, `INTROSPECCAO_DESATIVADA`,
  `INDISPONIVEL` ou `ERRO`) e os tipos. A introspecção só responde com o perfil `dev` dos subgrafos.
- `POST /api/graphql/execute` recebe `{query, subgraph}`, aceita só `catalog` e `reviews` e devolve o corpo GraphQL
  com o status HTTP e o tempo gasto no subgrafo.
- `SpaSecurityHeadersConfiguration` troca a CSP do `platform-starter` (feita para APIs) por uma que libera só a
  própria origem. Por isso o frontend não usa estilo nem script inline.

## Onde está cada coisa

| Caminho | Conteúdo |
|---|---|
| `src/main/java` | API, `IndexController` (rotas do Angular) e a CSP da SPA |
| `src/main/angular/src/app` | Telas (`schemas`, `query-builder`, `history`) e serviços |
| `src/main/angular/src/app/examples.ts` | Exemplos do Query Builder, conferidos contra os schemas reais |
| `src/main/angular/src/app/*-model.ts`, `response-view.ts`, `schema-utils.ts` | Regras sem Angular, testadas pelo `npm test` |
| `src/main/angular/src/styles.css` | Todo o visual: tokens de cor, tema claro e escuro |
| `src/test/java`, `src/test/js` | Testes do backend (JUnit) e do frontend (runner nativo do Node) |

O Gradle compila o Angular em `build/angular` e o coloca no classpath como `static/`; nada é gerado em `src/`.
As versões do Angular e do TypeScript ficam fixadas pelo `package-lock.json`.

O `npm start` chama o Angular CLI pelo `node` com `--disable-warning=DEP0060`, que cala apenas o aviso de
depreciação do `util._extend`. Quem usa essa API é o `http-proxy` 1.18.1, sem versão nova desde 2020, que o
`webpack-dev-server` do builder `browser` usa no proxy de `/api`. O builder `application` (Vite) já traz o proxy
corrigido; ao migrar para ele, a opção pode sair.

## Limitações

- Sem autenticação: uso local de laboratório.
- O histórico fica no `localStorage` do navegador (até 50 execuções), sem sincronização entre máquinas.
