# Cromo & Alma v2: mesa na nuvem, visual acabado e retratos nos tokens

Data: 2026-12-12. Parte da v1 (branch `main`, commit df683ac). Projeto em `D:\Roberto\Área de Trabalho\cromo-e-alma`.

## Por que

O Roberto gostou da ideia de um VTT, mas a v1 tem três problemas para ser usada de verdade:

1. **Os amigos precisam de VPN.** Hoje a mesa roda no PC dele, e os amigos entram pelo Tailscale ou pelo playit.gg. Ele quer "algo mais certo e que não dependesse de VPN nenhum": um link que os amigos abrem e pronto.
2. **O visual parece inacabado.** O tom é bom, mas falta acabamento: hoje são cores neon genéricas e a fonte do sistema.
3. **Os tokens são letras.** Ele quer tokens de verdade, feitos com o SpriteCook.

Também pediu um jeito mais prático de criar sala. Pela conversa, isso é abrir a mesa e chamar os amigos.

**O que é sucesso:** o Roberto abre `https://<nome>.onrender.com`, clica em "Mesa rápida", digita o próprio nome, clica em "Copiar convite" e cola no grupo. Os amigos abrem o link, digitam o nome e estão na mesa. No mapa, cada um vê um retrato, não uma letra. Ninguém instala nada nem liga VPN, e o PC do Roberto pode estar desligado.

## Objetivos

- **G1. Mesa na nuvem grátis.** O mesmo servidor Java roda no Render, plano Free, com deploy automático a partir do repositório do GitHub. As mesas ficam guardadas no Supabase, plano Free, porque o Render Free apaga o disco quando o servidor dorme.
- **G2. Continua rodando em casa.** `iniciar.bat` segue funcionando como hoje, com arquivos na pasta `dados`. O modo de guardar é escolhido pelo ambiente: com as variáveis do Supabase usa o Supabase; sem elas, usa arquivos.
- **G3. Mesa rápida e convite.** A mesa é criada só com o nome de quem cria. Um botão "Copiar convite" copia o link `https://.../?mesa=CODIGO` com uma frase pronta. Quem abre o link já encontra o código preenchido e só digita o nome.
- **G4. Proteções de internet**, porque a mesa fica pública:
  - limite de tentativas de senha de mestre;
  - limite de criação de mesas;
  - hash de senha mais forte (PBKDF2).
- **G5. Visual acabado**, na direção "cartaz de rua colado em concreto", descrita abaixo.
- **G6. Retratos nos tokens.**
  - Pixel art gerada no SpriteCook: um retrato por facção de ameaça (17) e um por arquétipo (6), mais alguns extras.
  - O token mostra o retrato recortado em círculo. O anel de vida e o anel de cor continuam.
  - Ameaças pegam o retrato da facção sozinhas.
  - O jogador escolhe o próprio retrato numa galeria, e o padrão é o do arquétipo.
- **G7. Código no GitHub**, no repositório que o Roberto criou, com instruções de deploy no `COMO-JOGAR.md`.

## Fora do escopo

- **Upload de imagem própria para token.** Fica para depois, porque precisa de armazenamento de arquivos à parte (o estado da mesa vai inteiro por SSE a cada mudança e não pode carregar imagens).
- **Plano pago, domínio próprio e várias instâncias do servidor.** O servidor continua sendo um processo só; o estado fica na memória e é salvo no Supabase.
- **Contas de usuário com login.** A identidade continua sendo o token da sessão no navegador, mais a senha de mestre.
- **Reescrever as regras ou o livro.** O livro só ganha o tema novo.

## O que não pode acontecer

- **Perder a mesa** porque o servidor dormiu ou foi reiniciado. Todo salvamento precisa chegar ao Supabase, e o servidor carrega tudo ao acordar.
- **Expor a chave do Supabase.** Ela fica só nas variáveis de ambiente do Render. Nunca vai para o repositório, para o cliente ou para o log.
- **Arte que imite a oficial:** logos, personagens canônicos, interface do jogo. Os retratos são de membros genéricos de cada facção, em estilo próprio. O aviso de fan-made continua em todas as telas.
- **Quebrar a v1:** os 97 testes continuam passando, e as mesas salvas em arquivo continuam abrindo.
- **Visual de template:** cards arredondados iguais, gradientes decorativos, um neon só.

## Restrições

- **Java sem dependências externas:** JDK, `com.sun.net.httpserver` e `java.net.http.HttpClient` para falar com a API REST do Supabase. Cliente em HTML, CSS e JS puro.
- **Fontes empacotadas no jar, sem CDN.** Os arquivos `.woff2` com licença OFL ficam em `web/fontes/`, com o arquivo de licença junto. Eles são baixados uma vez do repositório oficial `google/fonts` no GitHub, com a aprovação do Roberto.
- **SpriteCook:** a conta tem 40 créditos no plano Free. O gasto planejado é de 27 créditos: 3 imagens de 9 créditos (`gpt-image-2`, quality medium, 1K, 1:1), cada uma com uma grade 3×3 de retratos, recortadas aqui. Sobram 13 para refazer uma imagem. Os `asset_id` vão para `spritecook-assets.json` na raiz.
- **Render Free:**
  - o servidor dorme depois de 15 min sem requisições e acorda em cerca de 1 min;
  - o disco é apagado quando ele dorme;
  - 750 h por mês, que bastam para um serviço.
- **Supabase Free:** um projeto pausa depois de 7 dias sem uso e volta com um clique no painel. Isso fica explicado no `COMO-JOGAR.md`.
- **Contas e segredos:**
  - o Roberto cria as contas no Render e no Supabase;
  - a tabela é criada por migração SQL do repositório, aplicada pelo conector do Supabase só com a aprovação dele;
  - a chave `service_role` ele cola no painel do Render; ela nunca passa pelo chat.

## Caminhos considerados

1. **Render Free + Supabase (escolhido pelo Roberto).** Link fixo, grátis, PC desligado. O preço é que o primeiro acesso depois de um tempo parado leva cerca de 1 minuto e são duas contas. Também dá para migrar para o Render pago depois, trocando só o modo de guardar.
2. **Render Starter, cerca de US$ 7 por mês.** Não dorme e tem disco, mas é pago.
3. **Túnel fixo da Cloudflare no PC.** Precisa de domínio e do PC ligado. O túnel rápido, sem conta, não aceita SSE, então não serve.

Descartado: reescrever como site estático com Supabase Realtime. Seria refazer em JS as regras e o filtro do que cada jogador pode ver.

## Como fica

### G1, G2. Guardar mesas

- `Persistencia` vira uma interface `Armazem` com `salvar(Mesa)` e `carregarTodas()`, e tem duas implementações:
  - **`ArmazemArquivos`:** o código de hoje, sem mudança de comportamento.
  - **`ArmazemSupabase`:** usa `HttpClient` contra `SUPABASE_URL/rest/v1/mesas`, com o cabeçalho `apikey` e `Authorization: Bearer` usando a `SUPABASE_SERVICE_KEY`.
    - Salvar faz um upsert com `Prefer: resolution=merge-duplicates` do corpo `{codigo, dados, atualizada}`.
    - Carregar faz `GET ?select=codigo,dados`.
    - Uma falha de rede vira aviso no log e uma nova tentativa no próximo salvamento agendado, que já existe com atraso de 1 s. Antes de desligar (SIGTERM do Render), o servidor tenta salvar tudo, como hoje.
  - **Se o carregamento falhar ao acordar** (Supabase pausado ou fora do ar), o servidor não pode seguir com a lista vazia. Uma mesa nova poderia receber o código de uma mesa guardada, e o upsert a apagaria. Então ele tenta de novo a cada 10 s e, até carregar, responde `503` com "O arquivo de mesas está fora do ar. Se durar, reative o projeto no painel do Supabase." para criar ou entrar numa mesa.
  - **O health check do Render** é `GET /api/ping`. Ele responde 200 mesmo sem o carregamento, para o Render não reiniciar o serviço em loop.
- **Tabela:**
  ```sql
  create table mesas (codigo text primary key, dados jsonb not null, atualizada timestamptz not null default now());
  alter table mesas enable row level security;
  ```
  Não há políticas: só a `service_role` acessa.
- **`Main`:**
  - usa `PORT` do ambiente quando existe; senão usa `--porta`, e por fim 7077;
  - com `SUPABASE_URL` e `SUPABASE_SERVICE_KEY` presentes, usa o Supabase; senão usa `--dados`.
  - O log diz qual modo está em uso, sem mostrar a chave.
- **Deploy:**
  - `Dockerfile` em duas etapas: na primeira, a imagem `eclipse-temurin` com JDK compila e roda os testes (um `build.sh` equivalente ao `build.ps1`); na segunda, a imagem com JRE roda o jar.
  - `render.yaml` define o serviço web Free, o health check e as variáveis `SUPABASE_URL` e `SUPABASE_SERVICE_KEY` marcadas como `sync: false`, para o Roberto preencher no painel.
- **Não dormir no meio da sessão:** com a aba aberta, o cliente faz `GET /api/ping` a cada 5 min. O SSE sozinho pode não contar como tráfego para o Render.

### G3. Mesa rápida e convite

- **Tela inicial:**
  - Um bloco principal, "Mesa rápida", com um campo (seu nome) e um botão "Criar mesa".
  - Abaixo, "Entrar numa mesa", com o código e o nome.
  - "Mais opções" (fechado por padrão) traz o nome da mesa e uma senha própria.
- **Sem senha digitada, o servidor gera uma** de 4 palavras e a devolve uma única vez. Depois de criar, aparece:
  - **A senha de mestre**, com o botão "Copiar" e o aviso "Guarde: é com ela que você volta como mestre em outro computador".
  - **"Copiar convite"**, que copia `Bora jogar Cromo & Alma? Entra aqui: https://.../?mesa=CODIGO`.
- **Na mesa, o botão "Convidar"** do mestre copia o mesmo texto a qualquer hora.
- **O link `?mesa=CODIGO`** abre o formulário de entrar com o código preenchido e o foco no nome. Isso já existe; a tela só ganha o novo visual.
- **O link usa `location.origin`:** funciona igual em casa e na nuvem.

### G4. Proteções

- **Limitador em memória por IP:**
  - o IP vem do primeiro valor de `X-Forwarded-For` só quando `CONFIAR_PROXY=1`, que o `render.yaml` define; senão vem do endereço remoto;
  - senha de mestre errada: até 5 por minuto por IP e mesa, depois `429` com "Muitas tentativas. Espere um minuto.";
  - criação de mesas: até 10 por hora por IP e até 300 mesas no total, depois `429` ou `403` com mensagem clara.
- **Senha:**
  - **novas mesas:** PBKDF2-HMAC-SHA256 com 120 mil iterações e sal de 16 bytes, guardado como `pbkdf2$iter$sal$hash`;
  - **mesas antigas:** o SHA-256 com sal continua sendo verificado e é trocado por PBKDF2 no primeiro acerto.
- **Corpo de 1 MB e o bloqueio de `..`:** já existem e continuam.

### G5. Direção visual: cartaz de rua colado em concreto

A ideia é a parede de uma rua de Night City de madrugada: concreto, luz de poste de sódio e lambe-lambe. Cada cor tem um significado e não aparece fora dele.

| Nome | Hex | Uso |
|---|---|---|
| concreto | `#15171a` | fundo |
| reboco | `#1f2227` | painéis |
| junta | `#353941` | linhas e bordas |
| giz | `#e6e1d6` | texto |
| fuligem | `#8c9098` | texto secundário |
| sódio | `#f0ad2e` | ação principal, foco e seleção (a cor "da casa") |
| cromo | `#3ccfe0` | só cromo, implantes e netrunning |
| ruído | `#e8368f` | só Ruído e ciberpsique |
| sangue | `#e0483a` | perigo, dano e Morrendo |
| verde-farmácia | `#68cf88` | cura e sucesso |

- **Tipografia:**
  - **Big Shoulders Display** (OFL, condensada, de letreiro) nos títulos e no logotipo;
  - **Atkinson Hyperlegible** (OFL) no texto e na interface, com algarismos tabulares nos números;
  - nada de rótulos em caixa alta espaçada e nada de fonte mono para rótulos; a mono fica só nos dados rolados.
- **Superfícies:**
  - painéis planos de reboco com borda de 1 px de junta;
  - uma faixa de 3 px no topo, colorida pela função: sódio no geral, cromo no netrunning, ruído na ciberpsique;
  - raio de canto 2 px; sem sombras suaves nem gradientes de enfeite;
  - o fundo ganha uma textura de concreto sutil feita em CSS, sem imagem pesada.
- **O elemento memorável é um só: a tela inicial como um lambe-lambe.**
  - O logotipo em Big Shoulders vem enorme, levemente girado (−1,5°), sobre um papel giz com bordas irregulares feitas por máscara CSS.
  - A "Mesa rápida" vem como um canhoto de ingresso destacável.
  - O resto da interface é quieto e disciplinado.
- **Movimento:**
  - só uma animação de entrada, o cartaz "colando" na tela inicial;
  - nas ações, o retorno do que mudou: dado rolado, dano recebido;
  - `prefers-reduced-motion` desliga tudo isso.
- **Qualidade:**
  - contraste AA;
  - foco visível em sódio;
  - funciona em 360 px de largura: no celular, o mapa vira uma aba e não uma coluna.

Esboço da tela inicial:

```
┌──────────────────────────────────────────────┐
│  ░░ concreto ░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░   │
│   ╱‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾╲      │
│  │  CROMO & ALMA        (giz, girado)  │      │
│  │  Um RPG de rua sobre o preço de     │      │
│  │  cada implante.                     │      │
│   ╲____________________________________╱      │
│   ┌ - - - - - - - - - - - - - - - - - ┐       │
│   ¦ MESA RÁPIDA   Seu nome [_______]  ¦ ⟵ sódio│
│   ¦               [ Criar mesa ]      ¦       │
│   └ - - - - - - - - - - - - - - - - - ┘       │
│   Entrar numa mesa: código [______] nome [__] │
│   Fan-made, não oficial, sem fins comerciais. │
└──────────────────────────────────────────────┘
```

### G6. Retratos

- **Geração:**
  - 3 imagens no SpriteCook (`gpt-image-2`, quality medium, 1K, 1:1, `pixel: true`, fundo incluído), cada uma com uma grade 3×3 de bustos em 3/4, fundo liso escuro e a paleta da tabela acima;
  - 27 casas: 17 facções, 6 arquétipos e 4 extras (civil, corporativo, policial de rua, mercenário genérico);
  - cada prompt descreve membros genéricos pela estética de cada grupo (ex.: Maelstrom, rosto de cromo e ópticas vermelhas), sem logos, sem nomes e sem personagens canônicos.
- **Recorte:** um script Node em `ferramentas/recortar-retratos.mjs` corta a grade em 9 PNGs de 128×128. O PNG é decodificado e reescrito com `zlib` do próprio Node, sem dependências.
  - **Quando o recorte não é regular:** o script falha com uma mensagem clara, e o recorte é ajustado à mão pelas bordas medidas.
  - **Destino:** `web/img/retratos/<id>.png`. A lista fica em `web/img/retratos/indice.json`, com `{id, nome, grupo: "faccao"|"arquetipo"|"extra"}`.
- **Modelo:**
  - **Token** ganha `retrato` (id, opcional). Um token novo de PC usa o `retrato` da ficha; um de NPC usa o retrato da facção da ameaça.
  - **Ficha** ganha `retrato` (id, opcional, padrão `arquetipo-<id>`). Na aba Principal, o dono escolhe numa galeria.
  - **Retrato desconhecido ou ausente:** volta para a letra de hoje, então nada quebra.
- **No mapa:**
  - retrato em círculo, com o anel de cor do token e o arco de vida como hoje;
  - um selo de nível no canto: nenhum para capanga, um traço para tenente, dois para chefe;
  - **token oculto:** 40% de opacidade, visível só para o mestre, como hoje;
  - **quem está caído ou morto:** retrato em tons de cinza.
- **Pré-carregamento:** as imagens são carregadas uma vez num cache `Map<id, HTMLImageElement>`. O mapa redesenha quando cada uma chega.

### G7. GitHub

- **Remote:** `origin` aponta para o repositório do Roberto, e a `main` é enviada.
- **`.gitignore`:** continua como está (`out/`, `dados/`, `*.jar`, `.superpowers/`) e ganha `.env`.
- **`COMO-JOGAR.md` é reescrito**, com "Jogar pela internet (recomendado)" primeiro:
  1. Criar a conta no Supabase e o projeto.
  2. Rodar a migração.
  3. Criar a conta no Render com o GitHub e usar "New → Blueprint" com o repositório.
  4. Colar as duas variáveis.
  5. Abrir o link.
- **"Jogar em casa":** fica em segundo lugar, e o Tailscale e o playit.gg viram um apêndice.

## O que fica com quem constrói

- Os textos exatos dos prompts do SpriteCook, dentro das regras acima.
- A divisão do CSS em arquivos.
- O ajuste fino de espaçamentos e da textura de concreto.
- A organização dos testes, que seguem o executor próprio do projeto. Os testes Java não chamam a rede: `ArmazemSupabase` recebe o `HttpClient` por um enviador falso que pode ser trocado.

## Decisões minhas (o Roberto pode corrigir)

- **Paleta, fontes e o lambe-lambe da tela inicial:** são a minha leitura do "tom legal, mas inacabado".
- **A senha gerada de 4 palavras** no lugar de pedir uma senha.
- **Retratos por facção, não por ameaça,** para caber nos 40 créditos. Os níveis ganham um selo.
- **O upload de imagem própria fica para depois.**
- **O ping a cada 5 min** com a aba aberta, para o servidor não dormir no meio da sessão.
- **Limites:** 5 tentativas de senha por minuto, 10 mesas por hora por IP e 300 mesas no total.
