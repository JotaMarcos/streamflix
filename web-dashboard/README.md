# Web Dashboard — StreamFlix GraphQL Explorer

Interface web para exploração, documentação e execução de queries GraphQL contra os subgrafos federados: `catalog-dgs` e `reviews-dgs`.

## Arquitetura

```
┌─ Angular 18 (standalone components) [:4200 dev / :8083 prod]
│  ├─ Schemas: explorador de tipos GraphQL
│  ├─ Query Builder: editor + executor de queries
│  └─ Histórico: localStorage (50 últimas queries)
│
└─ Spring Boot 4.1.3 Backend [:8083]
   ├─ WebDashboardController: GET /api/graphql/introspect
   │  └─ Chama catalog-dgs:8081 e reviews-dgs:8082, mescla schemas
   └─ Serve SPA compilada em /static
```

## Desenvolvimento

```bash
# Terminal 1: Backend (Java)
./gradlew :web-dashboard:bootRun

# Terminal 2: Frontend (Node/Angular)
cd web-dashboard
npm start              # ng serve :4200 com proxy para localhost:8083
```

Acesse `http://localhost:4200/explorer` no navegador.

## Produção

```bash
./gradlew :web-dashboard:build    # compila Angular + JAR com SPA em /static
./gradlew :web-dashboard:bootRun  # server :8083
```

Acesse `http://localhost:8083` no navegador.

## Funcionalidades

**Schemas**: Listar todos os tipos GraphQL de ambos os subgrafos, com descrição e campos.

**Query Builder**:
- Editor com syntax highlighting (CodeMirror)
- Autocompletar (nomes de tipos/campos)
- Seletor de subgrafo (catalog ou reviews)
- Indicador de latência (ms)
- Resultado formatado em JSON

**Histórico**:
- Últimas 50 queries executadas
- Armazenado em localStorage (sessão do navegador)
- Remover query individual ou limpar tudo
- Visualizar resultado parcial (primeiros 500 chars)

## Configuração

**Variáveis de ambiente** (`.env` ou `src/main/resources/application.yaml`):

```yaml
streamflix:
  catalog-dgs-url: http://localhost:8081    # padrão
  reviews-dgs-url: http://localhost:8082    # padrão
```

**CORS**: catalog-dgs e reviews-dgs já estão configurados para aceitar requests de `:8083` (web-dashboard).

## Requisitos

- Node.js 20+, npm 11+, Angular CLI 20+
- JDK 25, Gradle 9

## Troubleshooting

| Erro | Causa | Solução |
|---|---|---|
| "Cannot GET /explorer" | Backend não servindo SPA | Executar `./gradlew :web-dashboard:build` antes do bootRun |
| CORS error no Query Builder | catalog/reviews-dgs não aceita requests | Verificar `spring.web.cors` em application.yaml deles |
| "Cannot GET /api/graphql/introspect" | Backend offline | Iniciar `./gradlew :web-dashboard:bootRun` |

## Notas

- Sem autenticação (ambiente de laboratório)
- Histórico é local (por máquina), não sincronizado
- TLS desabilitado (ver CLAUDE.md, Limitações)
