# Cromo & Alma v2 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Pôr a mesa na nuvem grátis (Render + Supabase) sem VPN, com "Mesa rápida" e convite, proteções de internet, visual "cartaz de rua colado em concreto" e retratos de pixel art do SpriteCook nos tokens.

**Architecture:**
- O servidor Java continua autoritativo e com um processo só. A persistência vira uma interface `Armazem` com duas implementações: arquivos (em casa) e Supabase REST via `java.net.http` (na nuvem). A escolha vem das variáveis de ambiente.
- O cliente continua em HTML/CSS/JS puro. Ganha tema novo, fontes empacotadas e retratos estáticos em `web/img/retratos/`.

**Tech Stack:** Java 21+ (javac `--release 21`, sem dependências), `com.sun.net.httpserver`, `java.net.http.HttpClient`, JS ES modules, Node (só para testes e para o script de recorte), Docker (imagem `eclipse-temurin:25`), Render Blueprint, Supabase (Postgres + PostgREST), SpriteCook MCP.

**Spec:** `docs/superpowers/specs/2026-12-12-cromo-e-alma-v2-design.md`

## Global Constraints

- Projeto em `D:\Roberto\Área de Trabalho\cromo-e-alma`; o trabalho é feito na branch `cromo-e-alma-v2`, criada a partir da `main`.
- Sem dependências externas em Java nem no cliente. O Node é só ferramenta de build e de teste.
- Todo texto de interface é em PT-BR. O aviso "Fan-made, não oficial, sem fins comerciais" fica em todas as telas.
- Nenhum logo, personagem canônico ou interface oficial de Cyberpunk 2077.
- `SUPABASE_SERVICE_KEY` nunca vai para o repositório, o cliente, o log ou o chat.
- Os 97 testes atuais continuam passando, e mesas salvas em arquivo pela v1 continuam abrindo.
- SpriteCook: no máximo 3 imagens (`gpt-image-2`, quality `medium`, `1K`, `1:1`, `pixel: true`, `bg_mode: include`), 27 créditos. Sobra para refazer só uma.
- Paleta exata: concreto `#15171a`, reboco `#1f2227`, junta `#353941`, giz `#e6e1d6`, fuligem `#8c9098`, sódio `#f0ad2e`, cromo `#3ccfe0`, ruído `#e8368f`, sangue `#e0483a`, verde-farmácia `#68cf88`.
- Fontes: Big Shoulders Display (títulos) e Atkinson Hyperlegible (texto), em `.woff2`, licença OFL, baixadas do repositório `google/fonts` no GitHub.
- Limites: 5 senhas de mestre erradas por minuto por IP+mesa; 10 mesas criadas por hora por IP; 300 mesas no total. PBKDF2-HMAC-SHA256 com 120 000 iterações e sal de 16 bytes.
- Render: o servidor dorme depois de 15 min sem requisições; o cliente faz ping a cada 5 min; o health check é `GET /api/ping`.
- Commits terminam com `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- Push só para o repositório que o Roberto informar, e só depois do endereço dele.

## Review Focus

1. **Supabase fora do ar quando o servidor acorda:** criar ou entrar responde `503` com a mensagem do spec, e nenhuma mesa guardada é sobrescrita. É coberto em Task 1 (`testeSemCarregarNaoCriaNemSobrescreve`).
2. **Supabase recusa o salvamento (401/500):** vira aviso no log sem a chave, e a mesa segue na memória e salva no próximo salvamento. É coberto em Task 2 (`testeErroDoSupabaseNaoVazaChave`).
3. **Amigos atrás do mesmo IP** (mesma casa ou celular em 4G com NAT): entrar e agir nunca são limitados; só criar mesa e senha errada são. É coberto em Task 3 (`testeMuitasEntradasDoMesmoIpPassam`).
4. **Retrato inválido vindo do cliente** (`../../x`, id desconhecido, texto enorme): o servidor guarda só ids que batem com `[a-z0-9-]{1,40}` e existem no índice; o cliente cai na letra. É coberto em Task 7 (`testeRetratoInvalidoEhIgnorado`).
5. **Reinício do servidor no meio da sessão** (dormiu ou houve deploy): tokens de jogador, fichas e mapa voltam do Supabase, e o mesmo token reconecta. É coberto em Task 2 (`testeIdaEVoltaPeloSupabaseFalso`).

---

### Task 1: Interface `Armazem` e espera pelo carregamento

**Files:**
- Create: `src/main/java/cromo/servidor/Armazem.java`
- Rename: `src/main/java/cromo/servidor/Persistencia.java` → `ArmazemArquivos.java` (`implements Armazem`)
- Modify: `src/main/java/cromo/servidor/GerenciadorMesas.java`, `src/main/java/cromo/servidor/ApiHandler.java`, `src/main/java/cromo/Main.java`
- Test: `src/test/java/cromo/servidor/PersistenciaTeste.java` (renomear usos), `src/test/java/cromo/servidor/ArmazemTeste.java` (novo, registrar em `TestesMain.CLASSES`)

**Interfaces:**
- Produces:
  - `interface Armazem { void salvar(Mesa m); List<Mesa> carregarTodas(); String descricao(); }`. `carregarTodas` pode lançar `RuntimeException` quando a fonte está fora do ar.
  - `final class ArmazemArquivos implements Armazem` com construtor `(Path pasta)`; o comportamento é o da `Persistencia`, e `descricao()` devolve `"arquivos em <pasta>"`.
  - `GerenciadorMesas(Armazem, Catalogo, Dados)`. O construtor não carrega mais: chama `iniciarCarregamento()`, que tenta `carregarTodas()` e, se falhar, agenda nova tentativa a cada 10 s.
  - `boolean carregado()`.
  - `criar` e `entrar` lançam `IndisponivelException` (nova, `extends RuntimeException`, em `cromo.servidor`) enquanto `!carregado()`. A mensagem é exatamente: `O arquivo de mesas está fora do ar. Se durar, reative o projeto no painel do Supabase.`
  - `ApiHandler` mapeia `IndisponivelException` para `503`.
  - Rota nova `GET /api/ping` → `200 {"ok":true,"carregado":<bool>}`.

- [ ] **Step 1: Escrever os testes que falham** em `ArmazemTeste`:
  - `testeSemCarregarNaoCriaNemSobrescreve`:
    - Um `Armazem` falso falha em `carregarTodas` nas 2 primeiras chamadas e, na 3ª, devolve uma mesa `"ABC234"`.
    - O teste usa `g.tentarCarregarAgora()`, um método de pacote que roda uma tentativa já, sem esperar 10 s.
    - Depois da 1ª tentativa: `Afirmar.lanca(IndisponivelException.class, () -> g.criar("N", "s"))` e `salvar` não foi chamado nenhuma vez.
    - Depois da 3ª: `g.carregado()` é verdade e `g.obter("ABC234")` está presente.
  - `testePingRespondeMesmoSemCarregar` (em `ServidorTeste`, com o armazém falso que sempre falha):
    - `GET /api/ping` → 200 e `carregado:false`;
    - `POST /api/mesas` → 503 com a mensagem exata.
- [ ] **Step 2: Rodar** `powershell -File build.ps1 -SoTestes`. Expected: erro de compilação (`Armazem`/`IndisponivelException` não existem).
- [ ] **Step 3: Implementar** como nas Interfaces. `PersistenciaTeste` passa a usar `ArmazemArquivos`. `Main` monta `new ArmazemArquivos(Path.of(dados, "mesas"))` e imprime `Mesas guardadas em: <descricao()>`.
- [ ] **Step 4: Rodar** `powershell -File build.ps1 -SoTestes`. Expected: `99 testes, 0 falhas`.
- [ ] **Step 5: Commit** `servidor: interface Armazem e espera pelo carregamento`.

### Task 2: `ArmazemSupabase`, variáveis de ambiente e deploy

**Files:**
- Create:
  - `src/main/java/cromo/servidor/ArmazemSupabase.java`
  - `build.sh`
  - `Dockerfile`
  - `.dockerignore`
  - `render.yaml`
  - `supabase/migrations/20261212000000_mesas.sql`
- Modify: `src/main/java/cromo/Main.java`, `src/main/resources/web/js/api.js`, `.gitignore` (acrescentar `.env`)
- Test: `src/test/java/cromo/servidor/ArmazemSupabaseTeste.java`, `src/test/java/cromo/MainTeste.java`

**Interfaces:**
- Consumes: `Armazem` (Task 1).
- Produces:
  - `interface Enviador { Resposta enviar(HttpRequest r) throws IOException, InterruptedException; }`, aninhada em `ArmazemSupabase`, com `record Resposta(int status, String corpo)`.
  - `ArmazemSupabase(String url, String chave, Enviador e)`, e a fábrica `ArmazemSupabase.real(String url, String chave)`, que usa `HttpClient` com timeout de 10 s.
    - `salvar`: `POST {url}/rest/v1/mesas` com os cabeçalhos `apikey: chave`, `Authorization: Bearer chave`, `Content-Type: application/json` e `Prefer: resolution=merge-duplicates,return=minimal`. O corpo é `[{"codigo":…,"dados":<mesa.paraMapa()>,"atualizada":<ISO-8601 agora>}]`.
    - Um status ≥ 300 vira `UncheckedIOException` com a mensagem `Supabase respondeu <status>`. Nunca põe o corpo da resposta nem a chave na mensagem.
    - `carregarTodas`: `GET {url}/rest/v1/mesas?select=codigo,dados` com os mesmos cabeçalhos de autenticação. Um status ≥ 300 lança. Uma linha inválida é ignorada com aviso, igual ao `ArmazemArquivos`.
    - `descricao()` → `"Supabase (" + host da url + ")"`.
  - `static Armazem Main.escolherArmazem(Map<String,String> env, String pastaDados)`: com `SUPABASE_URL` e `SUPABASE_SERVICE_KEY` não vazias, usa `ArmazemSupabase.real`; senão, `ArmazemArquivos`.
  - `static int Main.escolherPorta(Map<String,String> env, int portaArgs)`: usa `PORT` quando ela é um número válido; senão, `portaArgs`.
  - `api.js`: `iniciarPing()`, chamado ao conectar numa mesa, faz `fetch('/api/ping')` a cada 300 000 ms enquanto `document.visibilityState !== 'hidden'`.

- [ ] **Step 1: Escrever os testes que falham.**
  - **`testeSalvarMandaUpsertComCabecalhos`:** o `Enviador` falso guarda o `HttpRequest` e devolve 201. O teste confere:
    - o método `POST`;
    - a URI terminando em `/rest/v1/mesas`;
    - os cabeçalhos `Prefer` (contém `resolution=merge-duplicates`), `apikey` e `Authorization`;
    - o corpo JSON, lido de volta por um `BodySubscriber` simples no teste, com `codigo` igual ao da mesa.
  - **`testeIdaEVoltaPeloSupabaseFalso`:** um falso guarda em memória o que recebe no POST e devolve no GET. Dois gerenciadores, um depois do outro, usam o mesmo falso. A mesa volta com o mesmo token de jogador e a mesma ficha.
  - **`testeErroDoSupabaseNaoVazaChave`:** o falso devolve `401` com o corpo `{"message":"chave segredo-123 inválida"}`. `salvar` lança, e a mensagem não contém `segredo-123` nem `message`.
  - **`MainTeste.testeEscolheArmazemPeloAmbiente`:**
    - `Map.of()` → instância de `ArmazemArquivos`;
    - `Map.of("SUPABASE_URL","https://x.supabase.co","SUPABASE_SERVICE_KEY","k")` → `ArmazemSupabase`.
  - **`MainTeste.testeEscolhePorta`:**
    - `Map.of("PORT","10000")` com 7077 → 10000;
    - `Map.of("PORT","abc")` → 7077;
    - `Map.of()` → 7077.
- [ ] **Step 2: Rodar** `powershell -File build.ps1 -SoTestes`. Expected: erro de compilação.
- [ ] **Step 3: Implementar** `ArmazemSupabase` e os métodos de `Main`. `Main.main` passa a usar `escolherArmazem(System.getenv(), dados)` e `escolherPorta(System.getenv(), porta)`. A mensagem de Tailscale só aparece no modo arquivos.
- [ ] **Step 4: Rodar** `powershell -File build.ps1 -SoTestes`. Expected: `104 testes, 0 falhas`.
- [ ] **Step 5: Escrever `build.sh`**, que faz o mesmo que `build.ps1`:
  - compila `main` e `test`;
  - copia os recursos;
  - roda o `GeradorLivro`;
  - roda `cromo.TestesMain`;
  - roda os testes JS se houver `node`;
  - gera o jar.
  
  Ele usa `set -euo pipefail` e escolhe o separador do classpath assim: `:` no Linux, `;` quando `uname` começa com `MINGW` ou `MSYS`.
- [ ] **Step 6: Rodar** `bash build.sh` no Git Bash. Expected: `104 testes, 0 falhas` e `cromo-e-alma.jar` gerado.
- [ ] **Step 7: Escrever `Dockerfile`, `.dockerignore` e `render.yaml`.**
  - **`Dockerfile`, em duas etapas:**
    - `FROM eclipse-temurin:25-jdk AS build` → `COPY . .` → `RUN bash build.sh`;
    - `FROM eclipse-temurin:25-jre` → `COPY --from=build /app/cromo-e-alma.jar` → `CMD ["java","-jar","cromo-e-alma.jar"]`.
  - **`.dockerignore`:** `dados/`, `out/`, `*.jar`, `.git/`, `.superpowers/`.
  - **`render.yaml`:**
    - `services: - type: web`, `name: cromo-e-alma`, `runtime: docker`, `plan: free`, `healthCheckPath: /api/ping`;
    - `envVars`: `CONFIAR_PROXY=1`, `SUPABASE_URL` com `sync: false` e `SUPABASE_SERVICE_KEY` com `sync: false`.
  - **Migração:** o SQL do spec, com `create table if not exists`.
  - Se `docker` existir na máquina, rodar `docker build -t cromo .`. Senão, registrar no ledger que o Docker será verificado no primeiro deploy do Render.
- [ ] **Step 8: Commit** `nuvem: armazém Supabase, porta do ambiente e arquivos de deploy`.

### Task 3: Proteções de internet

**Files:**
- Create: `src/main/java/cromo/servidor/Limitador.java`, `src/main/java/cromo/mesa/Senhas.java`
- Modify:
  - `src/main/java/cromo/mesa/Mesa.java`: o hash e a verificação passam a usar `Senhas`; senha errada informada passa a ser negada;
  - `src/main/java/cromo/servidor/GerenciadorMesas.java`: limites de criação;
  - `src/main/java/cromo/servidor/ApiHandler.java`: IP do cliente e `429`.
- Test: `src/test/java/cromo/servidor/LimitadorTeste.java`, `src/test/java/cromo/mesa/SenhasTeste.java`, `ServidorTeste` (casos novos)

**Interfaces:**
- Produces:
  - **`Limitador(int maximo, Duration janela, Supplier<Instant> relogio)`:**
    - `boolean permitir(String chave)` conta e devolve `false` quando passa do limite na janela deslizante;
    - `void registrar(String chave)` só conta;
    - `boolean bloqueado(String chave)` só consulta.
    - Para não crescer sem fim, limpa as chaves velhas a cada 1000 chamadas.
  - **`Senhas`:**
    - `static String gerarHash(String senha)` devolve `"pbkdf2$120000$<salHex>$<hashHex>"`;
    - `static boolean conferir(String guardado, String salLegado, String senha)` aceita o formato `pbkdf2$` e o legado (SHA-256 de `sal+senha`, com o hash em hex);
    - `static boolean ehLegado(String guardado)`.
  - **`Mesa`:**
    - o construtor usa `Senhas.gerarHash`;
    - `verificarSenha` usa `Senhas.conferir` e, num acerto com hash legado, troca para PBKDF2 (`senhaHash` novo, `sal = ""`);
    - `entrar(...)` com `senha` não vazia e errada lança `AcaoNegada("Senha de mestre errada")` e não cria jogador.
  - **`GerenciadorMesas.criar(String nome, String senha, String ip)`:**
    - lança `AcaoNegada("Limite de mesas deste servidor atingido")` com ≥ 300 mesas;
    - lança `LimiteException` (nova, em `cromo.servidor`) com `"Muitas mesas criadas daqui. Espere uma hora."` quando o `Limitador(10, 1h)` por IP nega;
    - a versão antiga `criar(nome, senha)` vira `criar(nome, senha, "local")`.
  - **`GerenciadorMesas.entrar(codigo, nome, token, senha, ip)`:**
    - antes de conferir, `limiteSenha.bloqueado(ip + "|" + codigo)` → `LimiteException("Muitas tentativas. Espere um minuto.")`;
    - numa senha errada, `limiteSenha.registrar(...)` e relança;
    - a versão sem `ip` delega com `"local"`.
  - **`ApiHandler`:**
    - `static String ipDoCliente(HttpExchange ex, boolean confiarProxy)` usa o primeiro item de `X-Forwarded-For` quando `confiarProxy`; senão, `getRemoteAddress().getAddress().getHostAddress()`;
    - `LimiteException` → `429`;
    - `confiarProxy` vem de `"1".equals(System.getenv("CONFIAR_PROXY"))`, passado pelo construtor.

- [ ] **Step 1: Escrever os testes que falham.**
  - **`LimitadorTeste.testeJanelaDeslizante`**, com um relógio controlável:
    - 5 `permitir("a")` → `true`, e o 6º → `false`;
    - avançar 61 s → `true`;
    - `permitir("b")` não é afetado por `"a"`.
  - **`SenhasTeste`:**
    - `testeGeraEConfere`: `conferir(gerarHash("neon"), "", "neon")` → verdade; `"neom"` → falso; o hash começa com `pbkdf2$120000$`;
    - `testeAceitaLegadoETroca`: uma mesa com `sal="aa"` e `senhaHash = SHA-256("aa"+"neon")` em hex, depois de `verificarSenha("neon")`, fica com `senhaHash` começando com `pbkdf2$` e com `sal` vazio.
  - **`ServidorTeste`:**
    - `testeSenhaErradaDa403ESextaDa429`: uma mesa criada; 5 entradas com a senha errada → 403 `"Senha de mestre errada"`; a 6ª, mesmo com a senha certa → 429;
    - `testeMuitasEntradasDoMesmoIpPassam`: 30 entradas sem senha e 30 ações do mesmo IP → todas 200;
    - `testeLimiteDeCriacaoPorIp`: 10 criações → 200 e a 11ª → 429.
  - **Ajustar os testes da v1** que entravam com a senha errada esperando virar jogador comum: eles passam a não mandar senha.
- [ ] **Step 2: Rodar** `powershell -File build.ps1 -SoTestes`. Expected: erro de compilação.
- [ ] **Step 3: Implementar** como nas Interfaces.
- [ ] **Step 4: Rodar** `powershell -File build.ps1 -SoTestes`. Expected: `110 testes, 0 falhas`.
- [ ] **Step 5: Commit** `segurança: limites de criação e de senha, PBKDF2`.

### Task 4: Mesa rápida e convite (comportamento, sem o visual novo)

**Files:**
- Create: `src/main/java/cromo/mesa/PalavrasSenha.java`
- Modify:
  - `src/main/java/cromo/servidor/ApiHandler.java` (POST `/api/mesas`)
  - `src/main/resources/web/js/inicio.js`
  - `src/main/resources/web/js/api.js`
  - `src/main/resources/web/js/mesa.js` (botão "Convidar")
- Test: `ServidorTeste`, `src/test/java/cromo/mesa/PalavrasSenhaTeste.java`

**Interfaces:**
- Produces:
  - **`PalavrasSenha`:**
    - `static String gerar(Random r)` devolve 4 palavras sorteadas de uma lista fixa de 256 palavras PT-BR, minúsculas, sem acento, de 4 a 8 letras e sem repetir na lista, unidas por `-`;
    - em produção, usar `SecureRandom`.
  - **`POST /api/mesas`:**
    - aceita `senhaMestre` ausente ou vazia: nesse caso gera a senha com `PalavrasSenha` e devolve também `"senhaGerada": "<senha>"`;
    - `nome` ausente → `"Mesa de <nomeJogador>"`.
  - **`api.js`:**
    - `criarMesa(nome, senha, nomeJogador)` devolve o JSON inteiro;
    - `textoConvite(codigo)` → `` `Bora jogar Cromo & Alma? Entra aqui: ${location.origin}/?mesa=${codigo}` ``;
    - `copiar(texto)` usa `navigator.clipboard.writeText` e, se falhar, seleciona um `<textarea>` e chama `document.execCommand('copy')`;
    - depois de copiar: `toast('Convite copiado')` ou `toast('Senha copiada')`.
  - **`inicio.js`:**
    - **bloco "Mesa rápida":** campo `Seu nome` e botão `Criar mesa`;
    - **bloco "Entrar numa mesa":** campos `Código da mesa` e `Seu nome`, e um `<details>` "Sou o mestre" com a senha;
    - **"Mais opções"** (`<details>`) dentro da Mesa rápida: `Nome da mesa` e `Senha de mestre (opcional)`.
  - **Depois de criar com `senhaGerada`:** um painel mostra a senha com `Copiar senha` e `Copiar convite`, mais o texto "Guarde a senha: é com ela que você volta como mestre em outro computador." O botão `Ir para a mesa` continua o fluxo.
  - **`mesa.js`:** a barra do mestre ganha o botão `Convidar`, que copia `textoConvite(codigo)`.

- [ ] **Step 1: Escrever os testes que falham.**
  - `PalavrasSenhaTeste.testeQuatroPalavrasDaLista`: com `Random(42)`, o resultado tem 4 partes separadas por `-`, todas da lista; a lista tem 256 itens únicos.
  - `ServidorTeste.testeMesaRapidaGeraSenha`: `POST /api/mesas {"nomeJogador":"Rô"}` → 200 com `senhaGerada` de 4 partes. Entrar com essa senha → `mestre:true`.
- [ ] **Step 2: Rodar** `powershell -File build.ps1 -SoTestes`. Expected: erro de compilação.
- [ ] **Step 3: Implementar** o servidor e o cliente como nas Interfaces.
- [ ] **Step 4: Rodar** `powershell -File build.ps1`. Expected: `112 testes, 0 falhas`.
- [ ] **Step 5: Conferir no navegador** (servidor local na porta 7077, com dados num diretório do scratchpad):
  - Mesa rápida só com o nome → aparece a senha;
  - "Copiar convite" põe `…/?mesa=CODIGO` na área de transferência (conferir com `navigator.clipboard.readText()` pelo javascript_tool);
  - uma segunda aba com o link → o código vem preenchido e basta o nome.
- [ ] **Step 6: Commit** `mesa rápida: senha gerada e convite`.

### Task 5: Fontes e tema "cartaz de rua"

**Files:**
- Create:
  - `src/main/resources/web/fontes/BigShouldersDisplay.woff2`, `AtkinsonHyperlegible-Regular.woff2`, `AtkinsonHyperlegible-Bold.woff2`
  - `src/main/resources/web/fontes/OFL.txt` (as duas licenças)
- Modify: `src/main/resources/web/css/estilo.css`, `src/main/resources/web/js/inicio.js` (marcação do lambe-lambe), `src/main/resources/web/js/mapa.js` e `src/main/resources/web/js/editor-mapa.js` (cores do canvas lidas do CSS)
- Test: `src/test/js/tema.test.mjs`

**Interfaces:**
- Produces:
  - **Variáveis CSS:** `--concreto --reboco --junta --giz --fuligem --sodio --cromo --ruido --sangue --farmacia --fonte-titulo --fonte-texto`.
    - As antigas (`--fundo --painel --linha --texto --apagado --ciano --magenta --ambar --perigo --ok`) ficam como apelidos das novas durante a troca e são removidas no fim da task.
  - **Classes:**
    - `.faixa-cromo` e `.faixa-ruido` mudam a faixa de 3 px do topo de `.painel` e `.bloco`;
    - `.lambe` é o cartaz da tela inicial;
    - `.canhoto` é o bloco da Mesa rápida, com borda tracejada em sódio.
  - **`grade.js`:** `export function cor(nome)` lê `getComputedStyle(document.documentElement).getPropertyValue('--' + nome).trim()` com cache.
- **Regras visuais (do spec, sem inventar outras):**
  - painéis planos de reboco, com borda de 1 px de junta e raio de 2 px;
  - sem sombras suaves nem gradientes de enfeite (o fundo de concreto é feito com `repeating-radial-gradient` bem sutil, de opacidade ≤ 0,04);
  - títulos `h1` e `h2` em Big Shoulders, e só o `h1` em caixa alta;
  - sem rótulos em caixa alta espaçada; números em `font-variant-numeric: tabular-nums`;
  - **na tela inicial:**
    - o logo vem girado −1,5° sobre papel giz;
    - as bordas irregulares saem de `mask-image` com `conic-gradient` ou `polygon` em `clip-path`;
    - uma animação de "colar" de 400 ms, desligada por `prefers-reduced-motion`.
  - foco: `outline: 2px solid var(--sodio); outline-offset: 2px`;
  - abaixo de 760 px, mapa, ficha e chat viram abas.

- [ ] **Step 1: Escrever o teste que falha** em `tema.test.mjs`:
  - lê `estilo.css` e confere que as 10 variáveis existem com os hex exatos da paleta;
  - confere que `@font-face` aponta para os 3 arquivos em `/fontes/`;
  - confere que nenhum `#19f0ff`, `#ff2bd6` ou `#0c1120` sobra em `estilo.css`, `mapa.js` e `editor-mapa.js`.
- [ ] **Step 2: Rodar** `node src/test/js/tema.test.mjs`. Expected: falha "falta --concreto".
- [ ] **Step 3: Baixar as fontes** do repositório `google/fonts`, pelas URLs raw dos arquivos `.ttf` da família Big Shoulders (Display) e da Atkinson Hyperlegible. Os nomes exatos das pastas e dos arquivos são conferidos antes na listagem do repositório. A aprovação do download foi dada pelo Roberto.
  - Converter para woff2 só se houver ferramenta local; senão, servir `.ttf` e ajustar o teste e o `@font-face` para `.ttf`.
  - Registrar a escolha no ledger.
  - Copiar o `OFL.txt` de cada pasta.
- [ ] **Step 4: Reescrever `estilo.css`** e a marcação da tela inicial. Trocar as cores fixas do canvas por `cor('...')`.
- [ ] **Step 5: Rodar** `powershell -File build.ps1`. Expected: `112 testes, 0 falhas` e o teste JS de tema passando.
- [ ] **Step 6: Conferir no navegador**, com screenshot de cada tela:
  - tela inicial, ficha, mapa com tokens, livro em tela cheia, painel do mestre e celular (`resize_window` mobile);
  - em cada uma: contraste do texto fuligem sobre reboco ≥ 4,5:1 (calcular no javascript_tool) e foco visível com Tab.
  - Corrigir o que destoar e voltar o viewport para desktop.
- [ ] **Step 7: Commit** `visual: tema cartaz de rua e fontes empacotadas`.

### Task 6: Retratos no SpriteCook e recorte

**Files:**
- Create:
  - `ferramentas/recortar-retratos.mjs`
  - `src/test/js/recortar.test.mjs`
  - `src/main/resources/web/img/retratos/*.png` (27)
  - `src/main/resources/web/img/retratos/indice.json`
  - `spritecook-assets.json`
- Modify: `build.ps1` e `build.sh` (o teste JS novo entra pelo laço que já existe)

**Interfaces:**
- Produces:
  - **`indice.json`:** `[{ "id": "faccao-maelstrom", "nome": "Maelstrom", "grupo": "faccao" }, …]`.
    - **Ids das facções:** `faccao-` + o nome da facção do catálogo em minúsculas, sem acento, com espaço virando `-`: `maelstrom`, `tyger-claws`, `valentinos`, `6th-street`, `animals`, `voodoo-boys`, `scavengers`, `wraiths`, `aldecaldos`, `barghest`, `ncpd`, `maxtac`, `arasaka`, `militech`, `kang-tao`, `ciberpsicopatas`, `drones-e-mechs`.
    - **Ids dos arquétipos:** `arquetipo-solo`, `-netrunner`, `-tecnico`, `-nomade`, `-rockeiro`, `-fixer`.
    - **Ids dos extras:** `extra-civil`, `extra-corporativo`, `extra-policial`, `extra-mercenario`.
  - **`node ferramentas/recortar-retratos.mjs <grade.png> <pastaSaida> <id1,…,id9>`:**
    - decodifica PNG RGB/RGBA de 8 bits sem entrelaçamento, com `zlib.inflateSync` e os filtros 0–4;
    - corta a grade 3×3 em casas iguais, descartando 4% de margem por lado em cada casa;
    - reduz para 128×128 por vizinho mais próximo, para preservar o pixel art;
    - grava PNG RGBA com `zlib.deflateSync` e CRC32 próprio;
    - erra com mensagem clara se a imagem não for quadrada (diferença > 2%) ou se o formato não tiver suporte.
  - **`spritecook-assets.json`:** `[{ "asset_id": "...", "sha12": "...", "label": "retratos-grade-1" }, …]`.

- [ ] **Step 1: Escrever o teste que falha** em `recortar.test.mjs`. Ele gera uma grade sintética de 300×300 com 9 cores lisas, recorta e confere:
  - 9 arquivos;
  - cada um com 128×128;
  - o pixel central de cada um com a cor da sua casa;
  - erro claro para uma imagem de 300×200.
- [ ] **Step 2: Rodar** `node src/test/js/recortar.test.mjs`. Expected: falha "Cannot find module".
- [ ] **Step 3: Implementar** o script.
- [ ] **Step 4: Rodar** o teste. Expected: passa.
- [ ] **Step 5: Gerar as 3 grades no SpriteCook**, uma chamada `generate_game_art` por grade, `variations: 1`:
  - prompt em inglês: "3x3 grid of 9 separate pixel-art bust portraits, 3/4 view, each on a plain dark concrete background `#15171a`, even spacing, no text, no logos, no frames";
  - depois, a descrição de cada casa em ordem, com membros genéricos pela estética de cada grupo e nenhum personagem canônico;
  - `colors` com a paleta do spec;
  - **grade 1:** Maelstrom, Tyger Claws, Valentinos, 6th Street, Animals, Voodoo Boys, Scavengers, Wraiths e Aldecaldos;
  - **grade 2:** Barghest, NCPD, MaxTac, Arasaka, Militech, Kang Tao, ciberpsicopata, drone/mech e civil;
  - **grade 3:** os 6 arquétipos, corporativo, policial de rua e mercenário;
  - fazer o poll com o `poll.tool` devolvido; conferir os créditos antes e depois.
- [ ] **Step 6: Baixar cada `sprite_url`** para o scratchpad, olhar a imagem (Read) e recortar com o script.
  - Se uma grade vier irregular ou com texto ou logo, refazer só ela, com os 13 créditos que sobram, e registrar.
  - Olhar os 27 PNGs recortados num painel de contato (uma página HTML temporária no navegador) antes de comitar.
- [ ] **Step 7: Escrever `indice.json` e `spritecook-assets.json`**, com o sha12 de cada grade baixada.
- [ ] **Step 8: Commit** `arte: 27 retratos em pixel art (SpriteCook) e recortador`.

### Task 7: Retratos no modelo e no mapa

**Files:**
- Create: `src/main/java/cromo/regras/Retratos.java`
- Modify:
  - `src/main/java/cromo/mesa/Token.java`
  - `src/main/java/cromo/regras/Ficha.java`
  - `src/main/java/cromo/mesa/AcoesMapa.java`
  - `src/main/java/cromo/mesa/Acoes.java` (`ficha.atualizar`)
  - `src/main/resources/web/js/mapa.js`
  - `src/main/resources/web/js/ficha.js` (galeria)
  - `src/main/resources/web/css/estilo.css`
- Test: `src/test/java/cromo/regras/RetratosTeste.java`, `MapaTeste`, `AcoesTeste`

**Interfaces:**
- Consumes: `indice.json` (Task 6) e `cor()` (Task 5).
- Produces:
  - **`Retratos`**, que lê `web/img/retratos/indice.json` do classpath uma vez:
    - `boolean existe(String id)`;
    - `String daFaccao(String faccao)` (normaliza como na Task 6 e devolve `null` se não existir);
    - `String doArquetipo(String arquetipoId)`.
  - **`Token.retrato`** (texto, padrão `""`), incluído em `paraMapa` e em `deMapa`.
  - **`Ficha.retrato`** (texto, padrão `""`). `atualizarDe` só aceita valores com `Retratos.existe`; um valor inválido mantém o anterior.
  - **`token.criar`:**
    - **NPC:** `t.retrato = Retratos.daFaccao(am.faccao())` ou `""`;
    - **PC:** `t.retrato` = `f.retrato` se não vazio; senão `Retratos.doArquetipo(f.arquetipoId)` ou `""`.
  - **Mudar `Ficha.retrato`** atualiza o `retrato` dos tokens de PC dessa ficha.
  - **Nível no NPC:** `Npc` ganha o campo `nivel` (texto), preenchido em `Npc.de(am)` com `am.nivel()` e incluído em `paraMapa`/`deMapa`. O `estadoToken` no cliente lê `nivel` de `v.npcs[refId]` para desenhar o selo.
  - **`mapa.js`:**
    - cache `retratos = new Map()` de `HTMLImageElement` com `src = /img/retratos/<id>.png`; `onload` → `redesenhar()`;
    - desenho:
      - `drawImage` recortado em círculo (`clip`) com o raio de hoje;
      - `imageSmoothingEnabled = false`;
      - anel de cor e arco de vida como hoje;
      - selo: tenente com 1 traço sódio e chefe com 2, no canto inferior direito;
      - caído: `filter = 'grayscale(1)'`, e o X continua;
    - sem imagem carregada → a letra de hoje.
  - **`ficha.js`**, aba Principal, para o dono e o mestre: botão "Retrato", que abre uma galeria (os `indice.json` dos grupos arquétipo e extra primeiro, depois as facções) com botões `<img>` de 64 px. A escolha chama `salvar(f.id, { retrato: id })`.

- [ ] **Step 1: Escrever os testes que falham.**
  - **`RetratosTeste.testeIndiceCompleto`:**
    - as 17 facções do catálogo de ameaças têm `daFaccao` não nulo;
    - os 6 arquétipos têm `doArquetipo`;
    - os 27 ids existem como recurso `.png`.
  - **`MapaTeste.testeTokenNpcPegaRetratoDaFaccao`:** o NPC `maelstrom-capanga` → `faccao-maelstrom`.
  - **`MapaTeste.testeTokenPcPegaRetratoDaFichaOuArquetipo`:**
    - uma ficha netrunner sem retrato → `arquetipo-netrunner`;
    - depois de `ficha.atualizar {retrato:"extra-civil"}` → o token existente passa a `extra-civil`.
  - **`AcoesTeste.testeRetratoInvalidoEhIgnorado`:** `{retrato:"../../x"}`, `{retrato:"nao-existe"}` e um texto de 5000 caracteres mantêm o retrato anterior.
- [ ] **Step 2: Rodar** `powershell -File build.ps1 -SoTestes`. Expected: erro de compilação.
- [ ] **Step 3: Implementar** o servidor e o cliente.
- [ ] **Step 4: Rodar** `powershell -File build.ps1`. Expected: `116 testes, 0 falhas`.
- [ ] **Step 5: Conferir no navegador:**
  - o mapa "Bar de Mercenários" com 1 PC netrunner e 3 Tyger Claws (capanga, tenente e chefe) → retratos, selos 0/1/2 e arco de vida;
  - dano até cair → cinza e X;
  - trocar o retrato na galeria → o token muda nas duas abas;
  - token oculto visto pelo mestre com 40% de opacidade, e invisível para o jogador.
  - Fazer os screenshots e comparar com o spec.
- [ ] **Step 6: Commit** `tokens: retratos com selo de nível e galeria na ficha`.

### Task 8: Guia, GitHub e primeiro deploy

**Files:**
- Modify: `COMO-JOGAR.md`, `README.md`, `docs/DECISOES.md` (acrescentar as decisões da v2)

- [ ] **Step 1: Reescrever `COMO-JOGAR.md`**, com o passo a passo para iniciante, nesta ordem:
  1. Jogar pela internet (recomendado):
     - criar a conta e o projeto no Supabase;
     - aplicar a migração (pelo SQL Editor, colando o arquivo; ou eu aplico pelo conector com a sua aprovação);
     - pegar a URL do projeto e a `service_role` em Settings → API;
     - criar a conta no Render com o GitHub e usar New → Blueprint com o repositório;
     - colar as duas variáveis;
     - esperar o deploy e abrir o link;
     - o que fazer quando ele dorme (1 min no primeiro acesso);
     - o que fazer quando o Supabase pausa (Restore no painel).
  2. Mesa rápida e convite.
  3. Jogar em casa (`iniciar.bat`).
  4. Apêndice: Tailscale e playit.gg.
  5. Problemas comuns: 503, 429, link que não abre e a senha esquecida (a senha não tem recuperação; quem a perdeu cria outra mesa).
- [ ] **Step 2: Rodar** `powershell -File build.ps1`. Expected: `116 testes, 0 falhas` e `markdown: tudo certo`.
- [ ] **Step 3: Commit** `docs: guia da nuvem grátis e decisões da v2`.
- [ ] **Step 4: GitHub**, com o endereço informado pelo Roberto:
  - `git remote add origin <url>`;
  - fazer o merge da branch `cromo-e-alma-v2` na `main` só se o Roberto escolher isso no fechamento;
  - `git push -u origin <branch escolhida>`.
  - Se pedir login, o Roberto faz pelo Git Credential Manager ou pelo GitHub Desktop; eu não digito credenciais.
- [ ] **Step 5: Supabase:** com a aprovação do Roberto no chat, aplicar a migração pelo conector (`apply_migration`) no projeto que ele indicar. Conferir com `list_tables` que `mesas` existe com RLS ligado.
- [ ] **Step 6: Render:** o Roberto cria o Blueprint e cola as variáveis. Depois, abrir o link no navegador e conferir:
  - `/api/ping` → `carregado:true`;
  - Mesa rápida → convite;
  - entrar por uma segunda aba;
  - reiniciar o serviço (Manual Deploy no painel, feito por ele) → a mesa volta.
