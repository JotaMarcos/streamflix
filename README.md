# StreamFlix

Projeto de laboratório que reproduz, em escala didática, as práticas apresentadas na palestra
"How Netflix Uses Java: 2026 Edition" (Paul Bakker, JavaOne 2026).
Autor: João Marcos Aires Duarte.

## Passo a passo por tags

Cada passo da apostila e da apresentação corresponde a uma tag. Para acompanhar desde o início:

```bash
git tag -l                    # lista os passos
git checkout u1-p3-catalogo   # posiciona o projeto no Passo 1.3
./gradlew build               # cada tag compila e passa nos testes
git checkout main             # volta à versão final
```

| Nível | Passo | Tag | Entrega |
|---|---|---|---|
| Intermediário | 0 | `u0-ambiente` | Gradle 9, catálogo de versões, VS Code com Git Bash |
| Básico | 1.1 | `u1-p1-contrato` | Contrato Protobuf |
| Básico | 1.2 | `u1-p2-grpc` | Servidor gRPC de avaliações |
| Intermediário | 1.3 | `u1-p3-catalogo` | Subgrafo DGS do catálogo |
| Intermediário | 1.4 | `u1-p4-resenhas` | Subgrafo de resenhas com cliente gRPC resiliente |
| Avançado | 1.5 | `u1-p5-gateway` | Supergrafo federado |
| Básico | 2.1 | `u2-p1-starter` | Starter da plataforma |
| Intermediário | 2.2 | `u2-p2-auditoria` | Correção dos defeitos DEF-01 a DEF-08 |
| Avançado | 2.3 | `u2-p3-ci` | Portão de cobertura e CI |
| Básico | 3.1 | `u3-p1-gc` | Laboratório G1 x ZGC |
| Intermediário | 3.2 | `u3-p2-pinning` | Laboratório de pinning |
| Avançado | 3.3 | `u3-p3-contexto` | Perda de contexto e ScopedValue; cache AOT |
| Intermediário | 4.1 | `u4-p1-legado` | Serviço legado Spring Boot 3.5 |
| Avançado | 4.2 | `u4-p2-gabarito` | Diff do OpenRewrite e revisão humana |
| Intermediário | 5.1 | `u5-p1-alvo` | Bean lento como alvo |
| Avançado | 5.2 | `u5-p2-advisor` | Fluxo agêntico com Spring AI |
| Avançado | 5.3 | `u5-p3-solucao` | Correção revisada |
| Final | | `v1.0.0` | Projeto completo das unidades 1 a 5 |
| Complemento | | `v1.1.0` | Web Dashboard: explorador dos subgrafos (Esquemas, Query Builder, Histórico) |
| Complemento | | `v1.2.0` | Web Dashboard em Angular 22: segurança, desempenho e acessibilidade; comandos da Unidade 3 e do cache AOT |

## Arquitetura

```
cliente ──GraphQL──> gateway federado (Apollo Router :4000)
                        ├──> catalog-dgs  :8081  (Show: título, gênero, ano)
                        └──> reviews-dgs  :8082  (Show: resenhas e nota)
                                   └──gRPC──> ratings-grpc :9090
```

| Módulo | Papel |
|---|---|
| `platform-starter` | Starter corporativo: segurança, observabilidade, validação e limites de GraphQL |
| `ratings-api` | Contrato `.proto` compartilhado |
| `ratings-grpc` | Serviço interno gRPC |
| `catalog-dgs`, `reviews-dgs` | Subgrafos GraphQL federados (DGS) |
| `web-dashboard` | Explorador interativo (Angular 22 + Spring Boot): schemas, query builder, histórico |
| `startup-advisor` | Fluxo agêntico com Spring AI e Ollama |
| `runtime-lab` | Experimentos de ZGC, virtual threads e concorrência estruturada |
| `labs/legacy-sb3` | Serviço em Spring Boot 3.5 para o laboratório de migração |
| `gateway` | Composição do supergrafo e configuração do Router |

## Requisitos

JDK 25 (o Gradle baixa automaticamente se faltar), Node 24.15 ou mais recente (ou 22.22.3 em diante) com npm (o
build compila e testa o frontend do `web-dashboard`), Git, 8 GB de RAM.
Opcionais: Docker, Rover e Apollo Router, Ollama.

## Como executar

### Compilar e testar

```bash
./gradlew build                        # compila, testa e verifica cobertura JaCoCo
```

### Backend com desenvolvimento (GraphiQL + Introspecção)

**Opção 1: Iniciar tudo em background**
```bash
bash scripts/subir-servicos.sh         # empacota e inicia 3 serviços (sem GraphiQL)
SPRING_PROFILES_ACTIVE=dev bash scripts/subir-servicos.sh   # o mesmo, com GraphiQL e introspecção
bash scripts/parar-servicos.sh         # encerra os serviços
```

**Opção 2: Iniciar em terminais separados com perfil dev**
```bash
# Terminal 1
./gradlew :ratings-grpc:bootRun

# Terminal 2
./gradlew :catalog-dgs:bootRun --args='--spring.profiles.active=dev'

# Terminal 3
./gradlew :reviews-dgs:bootRun --args='--spring.profiles.active=dev'
```

Com o perfil `dev`, acesse GraphiQL em:
- http://localhost:8081/graphiql (catalog-dgs)
- http://localhost:8082/graphiql (reviews-dgs)

### Web Dashboard (explorador GraphQL)

Interface web para explorar e testar os subgrafos `catalog-dgs` e `reviews-dgs`. O navegador fala só com o
backend do dashboard (:8083), que repassa cada chamada ao subgrafo escolhido.

| Aba | O que mostra |
|---|---|
| Esquemas | A situação de cada subgrafo e os tipos de cada um, lado a lado. `Show` aparece nos dois: cada subgrafo contribui com os próprios campos. O botão "Montar consulta" leva um campo de `Query` para o Query Builder. |
| Query Builder | Editor com nove exemplos comentados: consulta simples, argumentos, entrada inválida, campo inexistente, limite de profundidade, SDL da federação e `_entities`. A resposta vem separada em `data` e `errors`, com status HTTP, tempo no subgrafo e tempo total. |
| Histórico | As últimas 50 execuções, guardadas no `localStorage` do navegador, com opção de reabrir no Query Builder. |

A introspecção vem desligada por padrão (`platform-starter`). Para a aba Esquemas funcionar, suba os serviços com
o perfil `dev`, cada comando num terminal:

```bash
SPRING_PROFILES_ACTIVE=dev bash scripts/subir-servicos.sh   # subgrafos com introspecção e GraphiQL
./gradlew :web-dashboard:bootRun                           # backend do dashboard :8083 (atuador :18083)
cd web-dashboard && npm start                              # frontend :4200 com recarga automática
```

Acesse http://localhost:4200. O `npm start` usa o `proxy.conf.json`, que encaminha `/api` para o :8083; por isso
não há CORS. O `bootRun` também roda `npm ci` e compila a versão de produção do Angular em
`web-dashboard/build/angular` (só quando o frontend muda): http://localhost:8083 serve a mesma interface sem o
terminal do `npm start`, mas não recarrega sozinho. Sem autenticação, o dashboard atende só a própria máquina
(`127.0.0.1`); as decisões de segurança, desempenho e acessibilidade estão no [README do módulo](web-dashboard/README.md).

Testes: o `./gradlew build`, e com ele o CI, roda os testes do backend (JUnit) e do frontend (`npm test`, incluindo a
verificação de acessibilidade dos templates). Para rodar só um lado: `./gradlew :web-dashboard:test` ou
`cd web-dashboard && npm test`.

Problemas comuns:

- **Esquemas mostra "introspecção desligada"**: os subgrafos subiram sem o perfil `dev`. Encerre-os com
  `bash scripts/parar-servicos.sh` e suba de novo com `SPRING_PROFILES_ACTIVE=dev`.
- **"não subiu em 120 s" e `Address already in use` em `logs/`**: instâncias antigas ainda ocupam as portas
  8081, 8082 ou 9090, e o `.pids` só guarda a última execução. No Windows, `netstat -ano | grep LISTENING | grep :8081`
  mostra o PID e `taskkill //F //PID <pid>` o encerra.
- **"O backend do dashboard (porta 8083) não respondeu"**: o `bootRun` não está rodando ou ainda está subindo.
- **"formato antigo"**: o frontend foi atualizado e o backend não; reinicie o `bootRun`.
- **O VS Code acusa "'imports' is only valid on a component that is standalone"**: o Angular Language Service ainda
  usa a versão do Angular de antes de uma troca de tag (a `v1.1.0` usa Angular 18; a `v1.2.0`, Angular 22) ou de um
  `npm ci`. Rode "Angular: Restart Angular Language Server" (Ctrl+Shift+P) ou recarregue a janela. Quem decide se há
  erro é o build (`./gradlew build`).
- **O dashboard não abre de outra máquina**: ele escuta só em `127.0.0.1` porque não tem autenticação. Para mostrar
  na rede da sala, suba com `SERVER_ADDRESS=0.0.0.0 ./gradlew :web-dashboard:bootRun`; qualquer um na rede poderá usá-lo.

### Gateway federado (opcional)

Requer Rover e Apollo Router instalados:
```bash
cd gateway
rover supergraph compose --config supergraph.yaml --output supergraph.graphql
router --config router.yaml --supergraph supergraph.graphql   # :4000
```

Ou use `rover dev` para composição local automática:
```bash
rover dev --config supergraph.yaml
```

### Laboratórios de runtime e cache AOT (Unidade 3)

Cada laboratório do `runtime-lab` é um programa `main` executado por uma tarefa do Gradle, com `--enable-preview`:

```bash
./gradlew :runtime-lab:gcG1          # Passo 3.1: pausas do G1 com heap de 1 GB
./gradlew :runtime-lab:gcZgc         # Passo 3.1: o mesmo programa com ZGC geracional
./gradlew :runtime-lab:pinning       # Passo 3.2: pinning de virtual threads (JEP 491)
./gradlew :runtime-lab:contextLoss   # Passo 3.3: perda de contexto e ScopedValue
```

**Cache AOT (Passo 3.3).** Numa execução de treino, o JDK 25 grava num arquivo as classes que a aplicação carregou, já
prontas para uso, e o perfil dos métodos mais usados ([JEP 483](https://openjdk.org/jeps/483), [JEP 514](https://openjdk.org/jeps/514)
e [JEP 515](https://openjdk.org/jeps/515)). As execuções seguintes partem desse arquivo e sobem mais rápido. O Spring
Boot só aproveita o cache com a aplicação extraída do jar
([documentação](https://docs.spring.io/spring-boot/reference/packaging/aot-cache.html)). Use o `java` do JDK 25
(confira com `java -version`) e pare os serviços antes, porque o `catalog-dgs` usa a porta 8081:

```bash
./gradlew :catalog-dgs:bootJar
java -Djarmode=tools -jar catalog-dgs/build/libs/catalog-dgs-1.0.0.jar extract --destination build/aot/catalog
cd build/aot/catalog
java -jar catalog-dgs-1.0.0.jar                  # sem cache: anote o "process running for" e encerre com Ctrl+C
java -XX:AOTCacheOutput=catalog.aot -Dspring.context.exit=onRefresh -jar catalog-dgs-1.0.0.jar   # treino
java -XX:AOTCache=catalog.aot -jar catalog-dgs-1.0.0.jar   # com cache: compare o tempo
```

Na máquina de referência (Windows 11, JDK 25), a mediana de 5 execuções alternadas caiu de 4,85 s para 3,03 s. O número
é o "process running for" da linha `Started CatalogApplication`: o tempo desde o início do processo. O cache acelera o
trabalho da JVM e do Spring, mas não a espera de 1,5 s do `CatalogWarmupCache`, que é proposital e serve de alvo para a
Unidade 5. O treino demora mais que uma subida comum (37 s nessa máquina) e mostra avisos `[warning][aot]` sobre classes
que ficam fora do cache: isso é esperado.

Para confirmar que a JVM usou o cache, acrescente `-XX:AOTMode=on`: se não puder usá-lo, ela para com "Unable to use
AOT cache" em vez de subir sem ele. É o que acontece, por exemplo, com o jar de `catalog-dgs/build/libs`, que não foi
extraído. O cache vale enquanto o jar e a versão do Java forem os mesmos: depois de um novo `bootJar` ou de trocar o
JDK, extraia e treine de novo. O `catalog.aot` fica em `build/`, fora do Git.

### Startup Advisor (análise de performance com IA)

Requer Ollama com `llama3.2`:
```bash
ollama pull llama3.2 && ollama serve    # Terminal separado
./gradlew :startup-advisor:bootRun     # Lê atuador em localhost:18081
```

Relatório salvo em `build/startup-report.md`.

---

**Nota:** Todos os comandos são bash. No Windows, execute-os no **Git Bash** (terminal padrão do VS Code
pelo `.vscode/settings.json` deste projeto); no Linux, em qualquer terminal bash.

## Decisões

| Decisão | Motivo |
|---|---|
| Spring Boot 4.1.3, e não 4.2.0 | O DGS 12.1.1 é compilado contra o Boot 4.1; no 4.2 há conflito de versão do graphql-java |
| Spring AI 2.0.3 | Linha compatível com o Boot 4.1 |
| Segurança por padrão | GraphiQL, introspecção e reflexão gRPC desligados; atuador só em 127.0.0.1 |
| Validação por lista de permissão | Entradas aceitas apenas no formato conhecido (`InputRules`) |
| Web Dashboard chama os subgrafos pelo próprio backend | O navegador fala só com a própria origem: sem CORS nos subgrafos e sem expor as portas deles |
| CSP própria no Web Dashboard | A política do starter (`default-src 'none'`) bloquearia o JavaScript da página; a do dashboard libera só `'self'` e exige Trusted Types (OWASP XSS Prevention Cheat Sheet) |
| Web Dashboard escuta só em `127.0.0.1` | Não há autenticação (OWASP A01:2025); `SERVER_ADDRESS` abre para a rede quando preciso |
| Bundles do dashboard em cache por um ano | O nome traz o hash do conteúdo e muda a cada build; o starter mandava `no-store` e o navegador baixava tudo de novo a cada visita |

## Limitações

- O transporte gRPC e HTTP está sem TLS para fins de laboratório; em produção use TLS ou mTLS.
- O `startup-advisor` produz recomendações de um LLM: revise como código de terceiros.
- O Web Dashboard não tem autenticação: por isso escuta só na máquina local.
- A auditoria completa de acessibilidade do Web Dashboard (axe, WCAG 2.2 A e AA) roda no navegador, fora do CI; o build
  confere a regra de teclado dos blocos com rolagem.
