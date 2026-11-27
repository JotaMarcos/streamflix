# Web Dashboard: StreamFlix Explorer

Interface web para explorar e testar os subgrafos `catalog-dgs` e `reviews-dgs`. Como subir e usar está no
[README principal](../README.md#web-dashboard-explorador-graphql); aqui fica o mapa do módulo.

## Como funciona

```
navegador ──> Angular 22 (:4200 com npm start, ou servido pelo próprio backend em :8083)
                 │  /api/graphql/introspect e /api/graphql/execute
                 v
              backend Spring Boot (127.0.0.1:8083) ──POST /graphql──> catalog-dgs :8081
                                                                 └──> reviews-dgs :8082
```

- O navegador nunca chama os subgrafos: o backend faz a chamada de servidor para servidor, então não há CORS.
- O backend também não registra CORS: o frontend usa URLs relativas, e o proxy do `npm start` usa `changeOrigin`, então
  o backend recebe o `Origin` da porta do dev server. Uma lista de origens recusaria com 403 os POSTs fora da 4200.
- `GET /api/graphql/introspect` consulta os dois subgrafos em paralelo (virtual threads) e devolve, para cada um, o
  status (`OK`, `INTROSPECCAO_DESATIVADA`, `INDISPONIVEL` ou `ERRO`) e os tipos. A introspecção só responde com o
  perfil `dev` dos subgrafos.
- `POST /api/graphql/execute` recebe `{query, subgraph}`, aceita só `catalog` e `reviews` e devolve o corpo GraphQL
  com o status HTTP e o tempo gasto no subgrafo.

## Segurança, desempenho e acessibilidade

| Decisão | Onde | Referência |
|---|---|---|
| Escuta só em `127.0.0.1` (a variável `SERVER_ADDRESS` muda) | `application.yml` | OWASP A01:2025: não há autenticação |
| CSP só da própria origem, com Trusted Types; COOP, CORP, COEP e Permissions-Policy | `SpaSecurityHeadersConfiguration` | OWASP XSS Prevention e HTTP Headers Cheat Sheets (A02:2025) |
| HttpClient sem JSONP; nada de script ou estilo inline (`inlineCritical: false`) | `main.ts`, `angular.json` | OWASP A05:2025 Injection, CWE-79 |
| Dependências sem vulnerabilidade conhecida, instaladas com `npm ci` | `package-lock.json`, `build.gradle.kts` | OWASP A03:2025 Software Supply Chain Failures |
| Bundles com hash em cache por um ano; `index.html` revalidado; API sem cache | `StaticAssetCacheConfiguration` | web.dev, cache HTTP |
| Angular sem zone.js, com OnPush e as abas Query Builder e Histórico carregadas sob demanda | `main.ts`, `app.routes.ts` | angular.dev |
| Blocos de código com rolagem alcançáveis pelo teclado e com nome acessível | templates, `src/test/js/acessibilidade.test.mjs` | WCAG 2.2, critério 2.1.1 Teclado |

## Onde está cada coisa

| Caminho | Conteúdo |
|---|---|
| `src/main/java` | API, `IndexController` (rotas do Angular), cabeçalhos de segurança e regras de cache da SPA |
| `src/main/angular/src/app` | Telas (`schemas`, `query-builder`, `history`) e serviços |
| `src/main/angular/src/app/examples.ts` | Exemplos do Query Builder, conferidos contra os schemas reais |
| `src/main/angular/src/app/*-model.ts`, `response-view.ts`, `schema-utils.ts` | Regras sem Angular, testadas pelo `npm test` |
| `src/main/angular/src/styles.css` | Todo o visual: tokens de cor, tema claro e escuro, foco visível |
| `src/test/java`, `src/test/js` | Testes do backend (JUnit) e do frontend (runner nativo do Node), com a verificação de acessibilidade dos templates |

O Gradle instala as dependências com `npm ci`, compila o Angular em `build/angular` (builder `application`, com
esbuild) e o coloca no classpath como `static/`; nada é gerado em `src/`. O `check` roda também o `npm test`, então
o `./gradlew build` e o CI cobrem backend e frontend. O `package-lock.json` fixa as versões: o Angular 22 pede
TypeScript 6.0 e Node 22.22.3, 24.15 ou 26 em diante.

## Limitações

- Sem autenticação: uso local de laboratório, por isso a escuta só em `127.0.0.1`.
- O histórico fica no `localStorage` do navegador (até 50 execuções), sem sincronização entre máquinas.
- O teste de acessibilidade do build confere a regra dos blocos com rolagem nos templates; a auditoria completa com
  axe (WCAG 2.2 A e AA) é feita no navegador e não roda no CI.
