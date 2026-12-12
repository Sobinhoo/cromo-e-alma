# Cromo & Alma Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Construir o RPG fan-made *Cromo & Alma*: um servidor Java sem dependências que serve um livro, fichas automáticas e uma mesa virtual em tempo real para jogar no navegador.

**Architecture:** O servidor Java (`com.sun.net.httpserver` com threads virtuais) é autoritativo. Ele guarda o estado de cada mesa, aplica ações em JSON vindas de `POST`, calcula todas as regras e envia a cada cliente, por SSE, um retrato filtrado do estado para aquele jogador. O cliente é HTML/CSS/JS puro, sem build. Os catálogos e o livro são JSON e Markdown dentro do `.jar`.

**Tech Stack:** Java (código `--release 21`, JDK 27 instalado em `C:\Program Files\Java\jdk-27.0.1.0.3`), JS ES modules, Canvas 2D, PowerShell (`build.ps1`). Sem Maven, Gradle, JUnit nem npm.

**Spec:** `docs/specs/2026-12-11-cromo-e-alma-design.md`

## Global Constraints

- Sem dependências externas. Só o JDK. Compilar com `javac --release 21 -encoding UTF-8`.
- Tudo em português do Brasil: interface, mensagens de erro, nomes de classes, métodos e campos JSON.
- Aviso **fan-made, não oficial, sem fins comerciais** na tela inicial, no capítulo 0 do livro e no README.
- Não copiar regras do Cyberpunk RED/2020. Nada de arte, logos ou interface oficiais. Personagens canônicos sem estatísticas.
- Porta padrão `7077`. Dados em `dados/mesas/{codigo}.json`.
- Visual: fundo escuro, neon ciano `#19f0ff` e magenta `#ff2bd6`. Dados de cromo sempre em ciano.
- Os números das regras vêm do spec §6. Quando o spec e o plano divergirem, vale o spec.
- Pacote Java raiz: `cromo`. Fontes em `src/main/java`, testes em `src/test/java`, recursos em `src/main/resources`.

## Review Focus

1. **Jogador recarrega a página ou cai a conexão no meio da sessão:** ele deve voltar como o mesmo jogador e com a mesma ficha (token no `localStorage`). Teste: `testeReentrarComMesmoTokenMantemJogador` (Task 9).
2. **Dois jogadores agem ao mesmo tempo:** nenhuma ação pode se perder. Teste: `testeAcoesConcorrentesNaoSePerdem` (Task 9).
3. **O servidor reinicia no meio da campanha:** fichas, mapas, névoa, shards e chat voltam iguais. Teste: `testePersistenciaIdaEVolta` (Task 10).
4. **Jogador tenta ver ou editar o que não pode** (ficha alheia, área sob névoa, NPC escondido, rolagem secreta, shard de outro, senha do mestre): a ação é negada e a informação é filtrada. Testes: `testeJogadorNaoEditaFichaAlheia`, `testeVisaoFiltraNevoaSegredosEShards` (Tasks 9 e 16).
5. **Entrada malformada ou absurda** (JSON inválido, ação desconhecida, pool de 1000 dados, atributo negativo, dano além da trilha, acentos em nomes): o servidor responde com erro claro ou limita o valor, e nunca cai. Testes: `testePoolLimitadoA30`, `testeDanoAlemDaTrilhaMata`, `testeAcaoDesconhecidaNegada`, `testeJsonInvalidoDaErro`, `testeUnicodeIdaEVolta` (Tasks 1, 2, 6, 9 e 11).

---

## Estrutura de arquivos

```
cromo-e-alma/
  build.ps1  iniciar.bat  README.md  COMO-JOGAR.md  .gitignore
  src/main/java/cromo/
    Main.java
    json/Json.java
    regras/  Dados.java DadosAleatorios.java Rolagem.java PedidoRolagem.java ResultadoRolagem.java
             Atributo.java Pericia.java Ficha.java Ancora.java Catalogo.java (records do catálogo dentro)
             Derivados.java NivelFerimento.java FaixaRuido.java Criacao.java Ciberware.java
             Combate.java TraumaTeam.java Ciberpsique.java Progressao.java Netrunning.java Braindance.java
    mesa/    Mesa.java Jogador.java Mapa.java Token.java Npc.java Shard.java Relogio.java CenaBD.java
             MensagemChat.java Iniciativa.java Acoes.java AcaoNegada.java Visao.java GeradorGig.java
    servidor/ Servidor.java ApiHandler.java ArquivosEstaticos.java CanaisSse.java GerenciadorMesas.java Persistencia.java
  src/main/resources/
    catalogos/ origens.json arquetipos.json armas.json armaduras.json implantes.json quickhacks.json
               talentos.json ameacas.json gigs.json mapas-exemplo.json
    livro/     indice.json 00-aviso.md … 17-glossario.md
    web/       index.html css/estilo.css
               js/ app.js api.js estado.js inicio.js mesa.js chat.js dados-ui.js ficha.js criacao.js
                   mapa.js editor-mapa.js iniciativa.js mestre.js livro.js markdown.js
  src/test/java/cromo/
    TestesMain.java Teste.java Afirmar.java DadosFixos.java
    json/JsonTeste.java regras/*Teste.java mesa/*Teste.java servidor/*Teste.java
```

---

## Fase 1: Regras em Java

### Task 1: Projeto, build, mini framework de testes e JSON

**Files:**
- Create: `.gitignore` (`out/`, `dados/`, `*.jar`), `build.ps1`, `iniciar.bat`
- Create: `src/test/java/cromo/Teste.java`, `Afirmar.java`, `TestesMain.java`, `DadosFixos.java`
- Create: `src/main/java/cromo/json/Json.java`
- Test: `src/test/java/cromo/json/JsonTeste.java`

**Interfaces:**
- Produces:
  - `@interface Teste` (RUNTIME, METHOD).
  - `Afirmar.verdade(boolean, String)`, `Afirmar.igual(Object esperado, Object obtido, String)`, `Afirmar.lanca(Class<? extends Throwable>, Runnable, String)`.
  - `TestesMain.main`: roda os métodos `@Teste` (static, sem args) das classes listadas em `CLASSES`, imprime `OK`/`FALHA` por teste e o total, e sai com código 1 se houver falha.
  - `DadosFixos implements cromo.regras.Dados`, construtor `DadosFixos(int... valores)`: devolve os valores em ordem e lança `IllegalStateException` quando acabam.
  - `Json.ler(String) -> Object`: objetos viram `LinkedHashMap<String,Object>`, arrays viram `ArrayList<Object>`, números inteiros viram `Long`, os demais viram `Double`. Lança `Json.ErroJson` (RuntimeException) com a posição do erro.
  - `Json.escrever(Object) -> String`: aceita Map, List, String, Number, Boolean, null, arrays `int[]`/`boolean[]` e objetos com método `Map<String,Object> paraMapa()`.
  - Helpers: `Json.texto(Map,String,String padrao)`, `Json.inteiro(Map,String,int padrao)`, `Json.lista(Map,String)`, `Json.mapa(Map,String)`.

- [ ] **Step 1:** `git init` em `cromo-e-alma/`. Criar o `.gitignore`. Fazer commit da pasta `docs/`.
- [ ] **Step 2:** Escrever `Teste`, `Afirmar` e `TestesMain` (com `CLASSES = { JsonTeste.class }`).
- [ ] **Step 3:** Escrever o `build.ps1`:
  - Localiza `jar.exe` (via `Get-Command jar`, senão `$env:JAVA_HOME\bin`, senão `C:\Program Files\Java\*\bin\jar.exe`).
  - Apaga `out/`.
  - Compila `src/main/java` para `out/classes` e copia `src/main/resources/*` para `out/classes`.
  - Compila `src/test/java` com classpath `out/classes` para `out/test`.
  - Roda `java -cp "out/classes;out/test" cromo.TestesMain`. Se falhar, para com `exit 1`.
  - Gera `cromo-e-alma.jar` com `--main-class cromo.Main`.
  - Aceita `-SemTestes` e `-SoTestes`.
- [ ] **Step 4:** Escrever `iniciar.bat` (`@echo off`, `java -jar "%~dp0cromo-e-alma.jar" %*`, `pause`).
- [ ] **Step 5: Testes que falham** em `JsonTeste`:
  - `testeLerObjetoAninhado`: `Json.ler("{\"a\":[1,2.5,true,null],\"b\":{\"c\":\"x\"}}")` → `a` = `[1L, 2.5, true, null]` e `b.c` = `"x"`.
  - `testeUnicodeIdaEVolta`: `Json.ler(Json.escrever(Map.of("nome","Ação ç ã — \"neon\"\n")))` devolve a mesma string. `"\u00e7"` também é lido como `ç`.
  - `testeEscreverArraysPrimitivos`: `Json.escrever(new int[]{1,2})` → `"[1,2]"`.
  - `testeJsonInvalidoDaErro`: `Afirmar.lanca(Json.ErroJson.class, () -> Json.ler("{\"a\":"))`. O mesmo vale para `"[1,]"` e `"nope"`.
- [ ] **Step 6:** Rodar `./build.ps1 -SoTestes`. Esperado: falha de compilação (não existe `Json`).
- [ ] **Step 7:** Implementar `Json`: parser recursivo descendente e escritor com escape de `" \ \n \r \t` e controles `<0x20` como `\uXXXX`.
- [ ] **Step 8:** Rodar `./build.ps1 -SoTestes`. Esperado: `4 testes, 0 falhas`.
- [ ] **Step 9:** Commit `"projeto: build, testes e json"`.

### Task 2: Rolagem (Pool de Rua e dados de cromo)

**Files:**
- Create: `regras/Dados.java`, `DadosAleatorios.java`, `PedidoRolagem.java`, `ResultadoRolagem.java`, `Rolagem.java`
- Test: `regras/RolagemTeste.java`

**Interfaces:**
- Produces:
  - `interface Dados { int d6(); }` e `DadosAleatorios` (com `SecureRandom`).
  - `record PedidoRolagem(String rotulo, int pool, int cromo, int dificuldade)`.
  - `record ResultadoRolagem(String rotulo, List<Integer> normais, List<Integer> cromo, int acertos, int dificuldade, int margem, boolean sucesso, int ruidoGerado, boolean desesperada, boolean complicacao)` com `paraMapa()`.
  - `Rolagem.rolar(Dados, PedidoRolagem) -> ResultadoRolagem`.
  - `Rolagem.POOL_MAXIMO = 30`.
  - `Rolagem.interpretarComando(String)` lê `"7d6 dif 2 cromo 2"` e devolve `PedidoRolagem`, ou lança `IllegalArgumentException("Comando de rolagem inválido")`.
- Regras:
  - O pool é limitado a 30, e o cromo a `min(cromo, pool)`.
  - Primeiro são rolados os dados normais (`pool − cromo`), depois os de cromo.
  - Normal: 5 ou 6 vale 1 acerto. Cromo: 5 vale 1, 6 vale 2, e 1 gera ruído +1.
  - `margem = acertos − dificuldade` e `sucesso = margem ≥ 0`.
  - `complicacao = (acertos == 0 && dificuldade > 0)`.
  - Pool < 1 é rolagem desesperada: 1 dado normal, só o 6 vale 1 acerto.

- [ ] **Step 1: Testes que falham:**
  - `testeAcertosNormaisECromo`: `rolar(new DadosFixos(6,5,1,2,6,1), new PedidoRolagem("x",6,2,2))` → `acertos 4`, `ruidoGerado 1`, `margem 2`, `sucesso true`, `normais [6,5,1,2]`, `cromo [6,1]`.
  - `testePoolLimitadoA30`: pool 1000 com `DadosFixos` de 30 valores 1 → `normais.size() == 30`.
  - `testeRolagemDesesperada`: pool 0 com dados (5) → `desesperada`, `acertos 0`. Com dados (6) → `acertos 1`.
  - `testeComplicacaoComZeroAcertos`: pool 2 dif 1 com dados (1,2) → `complicacao true`.
  - `testeInterpretarComando`: `"7d6 dif 2 cromo 2"` → `(…,7,2,2)`, `"3d6"` → `(…,3,0,0)`, e `"abc"` lança exceção.
- [ ] **Step 2:** Rodar os testes. Esperado: falha de compilação.
- [ ] **Step 3:** Implementar as classes. Registrar `RolagemTeste` em `TestesMain.CLASSES`.
- [ ] **Step 4:** Rodar `./build.ps1 -SoTestes`. Esperado: tudo passa.
- [ ] **Step 5:** Commit `"regras: rolagem com dados de cromo"`.

### Task 3: Atributos, perícias e Ficha

**Files:**
- Create: `regras/Atributo.java`, `Pericia.java`, `Ancora.java`, `Ficha.java`
- Test: `regras/FichaTeste.java`

**Interfaces:**
- Produces:
  - `enum Atributo { CORPO("Corpo"), REFLEXOS("Reflexos"), TECNICA("Técnica"), INTELECTO("Intelecto"), FRIEZA("Frieza") }` com `nome()`.
  - `enum Pericia` com as 20 perícias do spec §6.4, nesta ordem e com o atributo de cada uma: `ATLETISMO, BRIGA, INTIMIDACAO, RESISTENCIA, ARMAS_DE_FOGO, LAMINAS, ESQUIVA, PILOTAGEM, ENGENHARIA, MEDICINA, DEMOLICAO, SEGURANCA, NETRUNNING, INVESTIGACAO, CONHECIMENTO, PERCEPCAO, FURTIVIDADE, LABIA, SANGUE_FRIO, MANHA`. Cada uma tem `nome()` (com acento) e `atributo()`.
  - `class Ancora { String nome; int laco; boolean perdida(); }`.
  - `class Ficha`, com campos públicos mutáveis:
    - identidade: `id, donoId, nome, origem, arquetipo`;
    - atributos e perícias: `EnumMap<Atributo,Integer> atributos` (padrão 1), `EnumMap<Pericia,Integer> pericias` (padrão 0, pontos comprados);
    - âncoras e evolução: `List<Ancora> ancoras, List<String> talentos, List<String> implantes, List<String> armas`;
    - armadura e vida: `String armadura, int integridadeMarcada, int ferimentos, int turnosMorrendo, boolean morto`;
    - ciberpsique: `int ruido, List<String> cicatrizes`;
    - recursos: `int adrenalinaGasta, int ramAtual, int reducaoBrecha`;
    - progresso e economia: `int xp, int cred, int eddies, String estiloVida, String planoTrauma`;
    - texto livre: `String notas`.
  - `Ficha.paraMapa()` e `Ficha.deMapa(Map)`. As chaves de enum viram o `name()` e o `deMapa` ignora chaves desconhecidas.
  - `Ficha.limitar()` mantém atributos em 1–6, perícias em 0–5, laço em 0–3, ruído em 0–10 e não deixa valores negativos.

- [ ] **Step 1: Testes que falham:**
  - `testeFichaPadrao`: atributos todos 1, perícias 0, `ruido 0`.
  - `testeIdaEVoltaMapa`: ficha com CORPO 3, LAMINAS 2, âncora ("Mãe",2) e implante "mantis" → `Ficha.deMapa(Json.ler(Json.escrever(f)))` tem os mesmos valores.
  - `testeLimitar`: CORPO −4 → 1, LABIA 9 → 5, ruido 15 → 10.
  - `testePericiaTemAtributo`: `Pericia.NETRUNNING.atributo() == INTELECTO`, e `Pericia.values().length == 20`.
- [ ] **Step 2:** Rodar. Esperado: falha.
- [ ] **Step 3:** Implementar e registrar o teste.
- [ ] **Step 4:** Rodar. Esperado: passa.
- [ ] **Step 5:** Commit `"regras: ficha, atributos e perícias"`.

### Task 4: Catálogos (conteúdo JSON e carregador)

**Files:**
- Create: os 10 arquivos em `src/main/resources/catalogos/`
- Create: `regras/Catalogo.java`
- Test: `regras/CatalogoTeste.java`

**Interfaces:**
- Produces (records dentro de `Catalogo`):
  - `Origem(id, nome, List<Pericia> pericias, contato, divida, List<String> equipamento)`
  - `Arquetipo(id, nome, descricao, Map<Atributo,Integer> atributos, Map<Pericia,Integer> pericias, String talento, List<String> equipamento)`
  - `Arma(id, nome, Pericia pericia, int dano, boolean somaCorpo, int ignoraBlindagem, String alcance /*corpo|curta|media|longa*/, int preco, int cromo, String nota)`
  - `Armadura(id, nome, int blindagem, int preco)`
  - `Implante(id, nome, String parte, int capacidade, int preco, int cromo, Map<String,Integer> bonus, int ruidoUso, int ram, int espacosHack, String efeito)`. As chaves de `bonus` são `name()` de Pericia/Atributo ou `"BLINDAGEM"`.
  - `Quickhack(id, nome, String categoria /*Furtivo|Controle|Combate|Supremo*/, int ram, int rastro, String efeito)`
  - `Talento(id, nome, Atributo atributo, String tier /*Pivete|Mercenário|Veterano|Lenda*/, String efeito)`
  - `Ameaca(id, nome, faccao, String nivel /*Capanga|Tenente|Elite|Chefão*/, int reflexos, int frieza, int ataque, int defesa, int dano, int blindagem, int caixasTotal, List<String> implantes, String taticas)`
  - `Catalogo.carregar() -> Catalogo` (lê do classpath) com mapas `origens, arquetipos, armas, armaduras, implantes, quickhacks, talentos, ameacas` (id → record), mais `Map<String,Object> gigs` e `List<Object> mapasExemplo`.
  - `Catalogo.ESPACOS`: `Map<String,Integer>` com `{"Córtex Frontal":3,"Ótica":1,"Sistema Operacional":1,"Esqueleto":2,"Sistema Nervoso":2,"Circulatório":3,"Imunológico":2,"Tegumentar":2,"Mãos":1,"Braços":1,"Pernas":1}`.
  - `Catalogo.paraMapa()`.
- Conteúdo mínimo:
  - 3 origens (`nomade`, `garoto-de-rua`, `corpo`) e 6 arquétipos (`solo`, `netrunner`, `tecnico`, `nomade`, `rockeiro`, `fixer`), cada um somando exatamente 9 pontos extras de atributo e 14 de perícia e respeitando os máximos 4 e 3.
  - Cerca de 20 armas, incluindo `pistola` (dano 3), `revolver` 4, `submetralhadora` 3, `rifle` 5, `escopeta` 6, `sniper` 7, `katana` 4 com somaCorpo, `faca` 2 com somaCorpo, `punhos` 1 com somaCorpo, além de armas inteligentes e tech com cromo.
  - 5 armaduras (blindagem 1 a 4).
  - Cerca de 40 implantes cobrindo todas as partes:
    - `cyberdeck-basico` (SO, ram 4, espacosHack 3), `cyberdeck-militar` (ram 8, 6), `sandevistan` (SO, ruidoUso 1), `berserk` (SO, ruidoUso 2);
    - `kerenzikov` (Sistema Nervoso, ruidoUso 1), `mantis` (Braços, cromo 2), `bracos-gorila` (Braços, bonus BRIGA 2), `monofio` (Braços);
    - `lancador-projeteis` (Braços), `kiroshi` (Ótica, bonus PERCEPCAO 1), `subdermica` (Tegumentar, bonus BLINDAGEM 1).
  - 12 quickhacks (3 por categoria), 40 talentos (8 por atributo, 2 por tier).
  - Cerca de 30 ameaças cobrindo todas as facções do spec §6.15. Capangas com `caixasTotal 3`.
  - `gigs.json` com as chaves `fixers` (por distrito), `clientes`, `alvos`, `locais`, `complicacoes`. Use fixers fictícios próprios e descreva os do cânone só como referência no livro.
  - `mapas-exemplo.json` com 3 mapas (beco, bar, laboratório) no formato da Task 14.

- [ ] **Step 1: Testes que falham:**
  - `testeCarregaTudo`: os mapas têm tamanhos ≥ (3, 6, 20, 5, 40, 12, 40, 30).
  - `testeArquetiposRespeitamCriacao`: para cada arquétipo, a soma dos atributos (contando a base 1 dos não listados) é 14, cada atributo ≤ 4, a soma das perícias é 14 e cada uma ≤ 3.
  - `testeImplantesEmPartesValidas`: toda `parte` está em `ESPACOS`.
  - `testeReferenciasExistem`: o talento de cada arquétipo existe em `talentos`, e cada item de equipamento existe em `armas`, `armaduras` ou `implantes`.
- [ ] **Step 2:** Rodar. Esperado: falha.
- [ ] **Step 3:** Escrever os JSON e `Catalogo.carregar()`. Registrar o teste.
- [ ] **Step 4:** Rodar. Esperado: passa.
- [ ] **Step 5:** Commit `"regras: catálogos"`.

### Task 5: Derivados, validação de criação e instalação de ciberware

**Files:**
- Create: `regras/NivelFerimento.java`, `FaixaRuido.java`, `Derivados.java`, `Criacao.java`, `Ciberware.java`
- Test: `regras/DerivadosTeste.java`, `regras/CriacaoTeste.java`

**Interfaces:**
- Consumes: `Ficha`, `Catalogo`.
- Produces:
  - `enum NivelFerimento { ILESO, ARRANHADO, FERIDO, GRAVE, CRITICO, MORRENDO }` com `penalidade()` → 0, 0, 1, 2, 3, 3.
  - `enum FaixaRuido { ESTAVEL, ESTATICA, DISTORCAO, SURTO }`, com `FaixaRuido.de(int)` (0–3, 4–6, 7–9, 10) e `penalidadeSocial()` → 0, 1, 2, 2.
  - `record Derivados(...)` com os campos:
    - ferimentos: `int caixasPorNivel, int totalCaixas, NivelFerimento nivel, int penalidade`;
    - ciberware e ruído: `int capacidadeMax, int capacidadeUsada, int ruidoBase, int ruidoEfetivo, FaixaRuido faixa`;
    - recursos: `int adrenalinaMax, int iniciativa, int ramMax`;
    - armadura: `int blindagemArmadura, int blindagemImplantes, int blindagemAtual, int integridadeMax`;
    - pools: `Map<Pericia,Integer> pools, Map<Pericia,Integer> cromo, Map<String,Integer> poolsArmas`;
    - validação: `List<String> errosCriacao`.
  - Também tem `paraMapa()`.
  - `Derivados.calcular(Ficha, Catalogo) -> Derivados`.
- Fórmulas (spec §6.6–6.9):
  - `caixasPorNivel = 1 + Corpo/2` e `totalCaixas = 5 × caixasPorNivel`.
  - `nivel = ceil(ferimentos / caixasPorNivel)`, limitado a 5.
  - `capacidadeMax = 10 + (Corpo + Técnica) × 3`.
  - `ruidoBase = capUsada/10 + cicatrizes + âncoras perdidas`, e `ruidoEfetivo = max(ruido, ruidoBase)`.
  - `ramMax` = maior `ram` entre os implantes instalados + `Intelecto/2`. Sem deck, vale 0.
  - `blindagemAtual` = (`integridadeMarcada ≥ 3 × blindArmadura` ? 0 : `blindArmadura`) + bônus BLINDAGEM dos implantes.
  - `pool[p]` = atributo + perícia + 1 (se a origem dá a perícia) + bônus de implante na perícia e no atributo − penalidade, − `faixa.penalidadeSocial()` se `p.atributo()==FRIEZA` ou `p==INTIMIDACAO`.
  - `cromo[p]` = soma do `cromo` dos implantes cujo `bonus` cita `p`.
  - `poolsArmas[id] = pool[arma.pericia] + arma.cromo`, em que o cromo da arma vira dados de cromo na rolagem (Task 9).
- Também produz:
  - `Criacao.validar(Ficha, Catalogo) -> List<String>` com mensagens em português:
    - "Distribua exatamente 9 pontos de atributo (faltam N)";
    - "Atributo X acima de 4 na criação";
    - "Distribua exatamente 14 pontos de perícia";
    - "Perícia X acima de 3 na criação";
    - "Escolha uma origem";
    - "Defina 3 âncoras";
    - "Escolha 1 talento Pivete".
  - `Criacao.aplicarArquetipo(Ficha, Catalogo.Arquetipo)`.
  - `Ciberware.motivoBloqueio(Ficha, Catalogo, String implanteId) -> Optional<String>`, que devolve "Sem espaço em <parte>", "Capacidade insuficiente" ou "Só um Sistema Operacional".

- [ ] **Step 1: Testes que falham (`DerivadosTeste`):**
  - `testeValoresBasicos`: Corpo 3, Técnica 2, Frieza 2, Intelecto 3, implante `cyberdeck-basico` (capacidade conforme JSON) → `caixasPorNivel 2`, `totalCaixas 10`, `capacidadeMax 25`, `adrenalinaMax 2`, `ramMax 5`.
  - `testeNivelEPenalidade`: caixas 2 e ferimentos 3 → `FERIDO`, penalidade 1, e o pool de LAMINAS (Reflexos 3 + 2) passa a 4.
  - `testeRuidoBaseComCicatriz`: capacidade usada 12, 1 cicatriz e `ruido` 0 → `ruidoBase 2`, `ruidoEfetivo 2`.
  - `testePenalidadeSocialPorRuido`: `ruido` 5 (Estática) → o pool de LABIA cai 1, o de ARMAS_DE_FOGO não muda.
  - `testeBonusOrigemEImplante`: origem `nomade` (que dá PILOTAGEM) → o pool de PILOTAGEM inclui +1. Com `kiroshi`, PERCEPCAO tem +1.
  - `testeBlindagemQuebrada`: armadura blindagem 2, integridadeMarcada 6, `subdermica` → `blindagemAtual 1`.
- [ ] **Step 2: Testes que falham (`CriacaoTeste`):**
  - `testeArquetipoSoloValido`: depois de `aplicarArquetipo(solo)`, com origem e 3 âncoras definidas → `validar` vazio.
  - `testeErrosDePontos`: ficha zerada → a lista contém "Distribua exatamente 9 pontos de atributo (faltam 9)".
  - `testeBloqueioCiberware`: com `cyberdeck-basico` instalado, `sandevistan` devolve "Só um Sistema Operacional". Com Corpo 1 e Técnica 1 (capacidade 16), um implante que estoure o limite devolve "Capacidade insuficiente".
- [ ] **Step 3:** Rodar. Esperado: falha.
- [ ] **Step 4:** Implementar e registrar os testes.
- [ ] **Step 5:** Rodar. Esperado: passa.
- [ ] **Step 6:** Commit `"regras: derivados, criação e ciberware"`.

### Task 6: Combate, Morrendo e Trauma Team

**Files:**
- Create: `regras/Combate.java`, `regras/TraumaTeam.java`
- Test: `regras/CombateTeste.java`

**Interfaces:**
- Produces:
  - `Combate.dificuldadeDistancia(String faixa /*curta|media|longa|extrema*/, String cobertura /*nenhuma|meia|total*/) -> int`, onde as faixas valem 1, 2, 3 e 4 e a cobertura soma 0, 1 ou 2.
  - `Combate.faixaPorDistancia(int casas) -> String`: até 6 curta, até 15 media, até 30 longa, acima extrema.
  - `record ResultadoDano(int danoFinal, int absorvido, boolean integridadeMarcada, NivelFerimento nivelAntes, NivelFerimento nivelDepois, boolean entrouMorrendo, boolean morreu)`.
  - `Combate.aplicarDano(Ficha, Catalogo, int danoBruto, int ignoraBlindagem) -> ResultadoDano`:
    - Usa a blindagem efetiva: `max(0, blindagemAtual − ignoraBlindagem)`.
    - `danoFinal = max(0, bruto − blind)`, e o ataque marca 1 de integridade se a armadura absorveu algo e a parte dela for maior que 0.
    - Soma os ferimentos. Se passarem de `totalCaixas`, o personagem fica `morto`. Se chegarem ao nível MORRENDO, `turnosMorrendo` vai para 1 se estava em 0.
  - `Combate.danoBruto(Catalogo.Arma, Ficha, int margem) -> int` = dano + (somaCorpo ? Corpo/2 : 0) + margem.
  - `Combate.testeMorrendo(Dados, Ficha) -> ResultadoRolagem`: pool Corpo, dif `turnosMorrendo`. Uma falha deixa `morto`, um sucesso faz `turnosMorrendo++`.
  - `Combate.estabilizar(Ficha)` zera `turnosMorrendo` e mantém os ferimentos.
  - `TraumaTeam.chegada(Dados, String plano /*Prata|Ouro|Platina*/, String local) -> OptionalInt`: Prata d6+2, Ouro d6, Platina (d6+1)/2. Em local "Dogtown" ou "Badlands" (sem diferenciar maiúsculas) devolve vazio.

- [ ] **Step 1: Testes que falham:**
  - `testeDificuldade`: (longa, meia) = 4 e (curta, nenhuma) = 1. `faixaPorDistancia(6)=curta`, `(7)=media` e `(31)=extrema`.
  - `testeDanoComBlindagemEIntegridade`: armadura 2 + subdérmica 1, bruto 5 → `danoFinal 2`, `absorvido 3`, integridade 1.
  - `testeEntraMorrendo`: Corpo 1 (1 caixa por nível), 4 ferimentos, dano 1 → `entrouMorrendo`, `turnosMorrendo 1`, não morto.
  - `testeDanoAlemDaTrilhaMata`: Corpo 1, 5 ferimentos, dano 1 → `morreu`.
  - `testeMorrendoFalhaMata`: `turnosMorrendo 2`, Corpo 2, dados (1,2) → `morto`.
  - `testeTraumaTeam`: Ouro com dado (4) → 4. Prata com (4) → 6. Platina com (5) → 3. ("Ouro", "dogtown") → vazio.
- [ ] **Step 2:** Rodar. Esperado: falha.
- [ ] **Step 3:** Implementar e registrar.
- [ ] **Step 4:** Rodar. Esperado: passa.
- [ ] **Step 5:** Commit `"regras: combate letal"`.

### Task 7: Ciberpsique, âncoras, adrenalina e progressão

**Files:**
- Create: `regras/Ciberpsique.java`, `regras/Progressao.java`
- Test: `regras/CiberpsiqueTeste.java`

**Interfaces:**
- Produces:
  - `Ciberpsique.adicionar(Ficha, Catalogo, int n) -> boolean surto`: `ruido = min(10, ruidoEfetivo + n)` e devolve se chegou a 10.
  - `Ciberpsique.resolverSurto(Ficha, String cicatriz)` faz `ruido = 6` e adiciona a cicatriz.
  - `Ciberpsique.visitar(Ficha, Catalogo, int indiceAncora)` faz `ruido = max(base, ruidoEfetivo − 2 × laco)`.
  - `Ciberpsique.lembrar(Ficha, Catalogo, int indiceAncora)` faz `ruido = max(base, ruidoEfetivo − 3)` e `laco−1`. Lança `IllegalStateException("Âncora perdida")` se o laço já for 0.
  - `Ciberpsique.gastarAdrenalina(Ficha, Catalogo)` lança `IllegalStateException("Sem adrenalina")` se `adrenalinaGasta ≥ Frieza`.
  - `Ciberpsique.novaSessao(Ficha)` zera `adrenalinaGasta`.
  - `Progressao.custo(String tipo /*pericia|atributo|talento*/, int novoNivel) -> int` → `novo × 2`, `novo × 5`, `4`.
  - `Progressao.comprar(Ficha, Catalogo, String tipo, String alvo)` valida o XP, os máximos (atributo 6, perícia 5) e o tier do talento (atributo ≥ 2, 3, 4 ou 5 e Cred ≥ 0, 3, 6 ou 9). Lança `IllegalStateException` com o motivo em português.

- [ ] **Step 1: Testes que falham:**
  - `testeSurto`: ruido 8 + 2 → `true`. `resolverSurto` → ruido 6 e base +1.
  - `testeVisitarNaoDesceDoBase`: base 2, ruido 5, laço 2 → 2.
  - `testeLembrarConsomeLaco`: ruido 7, laço 1 → ruido 4, laço 0, âncora perdida e base +1. Chamar de novo lança exceção.
  - `testeAdrenalina`: Frieza 1 → a primeira compra funciona e a segunda lança "Sem adrenalina".
  - `testeProgressao`: custos (pericia, 3) = 6, (atributo, 4) = 20, (talento, 0) = 4. Talento Veterano com Cred 2 lança uma mensagem que contém "Street Cred".
- [ ] **Step 2:** Rodar. Esperado: falha.
- [ ] **Step 3:** Implementar e registrar.
- [ ] **Step 4:** Rodar. Esperado: passa.
- [ ] **Step 5:** Commit `"regras: ciberpsique e progressão"`.

### Task 8: Netrunning e Braindance

**Files:**
- Create: `regras/Netrunning.java`, `regras/Braindance.java`, `mesa/CenaBD.java`
- Test: `regras/NetrunningTeste.java`

**Interfaces:**
- Produces:
  - `record ResultadoHack(ResultadoRolagem rolagem, int ramGasta, int rastroAvanco)`.
  - `Netrunning.executar(Dados, Ficha, Catalogo, Catalogo.Quickhack q, int ice) -> ResultadoHack`:
    - custo = `max(1, q.ram − reducaoBrecha)`; lança `IllegalStateException("RAM insuficiente")` se `ramAtual < custo`;
    - pool NETRUNNING contra `ice`, com o cromo do deck;
    - gasta o custo, e o rastro avança `q.rastro`.
  - `Netrunning.brecha(Dados, Ficha, Catalogo, int ice) -> ResultadoHack`: o custo é 0, o rastro avança 1, e `reducaoBrecha += acertos`.
  - `Netrunning.recuperar(Ficha, Catalogo)` faz `ramAtual = min(ramMax, ramAtual + 2)`.
  - `class CenaBD { String id, titulo; Map<String,List<Pista>> camadas /*Visual, Áudio, Térmica*/; Map<String,Integer> reveladas; record Pista(String texto, int dificuldade); paraMapa/deMapa }`.
  - `Braindance.revelar(CenaBD, String camada, int acertos) -> List<String> novas`: a partir da próxima pista não revelada, enquanto `acertos ≥ dif`, revela a pista e desconta `acertos −= dif`.

- [ ] **Step 1: Testes que falham:**
  - `testeHackGastaRamERastro`: ramAtual 5, `curto-circuito` (ram conforme JSON), dados suficientes → `ramAtual` reduzido e `rastroAvanco == q.rastro()`.
  - `testeRamInsuficiente`: ramAtual 0 → lança exceção.
  - `testeBrechaReduzCusto`: brecha com 2 acertos → `reducaoBrecha 2`, e o próximo hack de ram 3 custa 1.
  - `testeRecuperarLimitado`: ramMax 5, atual 4 → 5.
  - `testeRevelarPistas`: dificuldades [1,2,1] e acertos 3 → revela 2 pistas e `reveladas["Visual"] == 2`. Mais 1 acerto → revela a 3ª.
- [ ] **Step 2:** Rodar. Esperado: falha.
- [ ] **Step 3:** Implementar e registrar.
- [ ] **Step 4:** Rodar. Esperado: passa.
- [ ] **Step 5:** Commit `"regras: netrunning e braindance"`.

---

## Fase 2: Servidor

### Task 9: Mesa, ações básicas e visão filtrada

**Files:**
- Create: `mesa/Mesa.java`, `Jogador.java`, `MensagemChat.java`, `Acoes.java`, `AcaoNegada.java`, `Visao.java`
- Test: `mesa/AcoesTeste.java`

**Interfaces:**
- Consumes: todas as regras (Tasks 2 a 8).
- Produces:
  - `record Jogador(String id, String nome, String token, boolean mestre)`.
  - `class MensagemChat { String id, autorId, autorNome, tipo /*texto|rolagem|sistema*/, texto; Map<String,Object> rolagem; boolean secreta; long quando; }`. O chat guarda no máximo **300** mensagens.
  - `class Mesa` com:
    - identidade e acesso: `codigo, nome, senhaHash, sal`;
    - jogadores e fichas: `Map<String,Jogador> jogadores, Map<String,Ficha> fichas`;
    - chat: `List<MensagemChat> chat`;
    - campos preenchidos nas Tasks 14 e 16: `Map<String,Mapa> mapas`, `String mapaAtivo`, `Map<String,Token> tokens`, `Map<String,Npc> npcs`, `Iniciativa iniciativa`, `Map<String,Shard> shards`, `Map<String,Relogio> relogios`, `Map<String,CenaBD> cenas`;
    - grupo: `int calor, int credGrupo`;
    - versão: `long versao`, incrementada a cada ação aplicada.
  - `Mesa.paraMapa()` e `Mesa.deMapa(Map)` fazem o estado completo, para persistir.
  - `Mesa.verificarSenha(String)` usa SHA-256(sal + senha).
  - `Mesa.entrar(String nome, String token, String senha) -> Jogador`: com um token conhecido, devolve o mesmo jogador. A senha correta torna a pessoa mestre. Sem token, gera `UUID`.
  - `class AcaoNegada extends RuntimeException` com mensagem em português.
  - `Acoes.aplicar(Mesa, String jogadorId, Map<String,Object> acao, Dados, Catalogo) -> void`: roda dentro de `synchronized(mesa)`, incrementa `versao` e lança `AcaoNegada`. Tipos nesta task:
    - `chat {texto}`. Se o texto começa com `/r `, vira rolagem via `Rolagem.interpretarComando`, e `/rs ` faz uma rolagem secreta (só para o mestre).
    - `rolar {pool, cromo, dificuldade, rotulo, secreta}`.
    - `ficha.criar {}`: cria uma ficha com `donoId = jogadorId`. O jogador tem só 1 ficha, e o mestre pode ter várias.
    - `ficha.atualizar {fichaId, ficha:{...}}`: faz merge e chama `limitar()`.
    - `ficha.arquetipo {fichaId, arquetipoId}`.
    - `ficha.implante {fichaId, implanteId, instalar:bool}`, usando `Ciberware.motivoBloqueio`.
    - `rolar.pericia {fichaId, pericia, dificuldade}`.
    - `rolar.arma {fichaId, armaId, dificuldade}`: no sucesso, publica o dano bruto (`Combate.danoBruto`).
    - `dano {fichaId, bruto, ignoraBlindagem}`.
    - `morrendo.testar {fichaId}` e `estabilizar {fichaId}`.
    - `ruido {fichaId, n}`. Um surto gera uma mensagem de sistema "⚠ SURTO".
    - `ancora.visitar|ancora.lembrar {fichaId, indice}`.
    - `adrenalina {fichaId, uso:"rerolar"|"reduzir"}`. Rerolar reaproveita a última rolagem do jogador e rola de novo os dados sem acerto. Reduzir subtrai 2 do último dano da ficha.
    - `hack {fichaId, quickhackId, ice, relogioId?}` e `brecha {fichaId, ice, relogioId?}`, que avançam o relógio quando ele é dado.
    - `bd.rolar {fichaId, cenaId, camada}`.
    - `xp.comprar {fichaId, tipo, alvo}`.
    - `sessao.nova {}` (só mestre).
    - Qualquer outro tipo dá `AcaoNegada("Ação desconhecida: X")`.
  - Permissões: quem não é mestre só age em fichas com `donoId == jogadorId`. O resto dá `AcaoNegada("Você não pode mexer nesta ficha")`.
  - Toda rolagem gera uma `MensagemChat` com o `ResultadoRolagem.paraMapa()`, e o ruído de cromo é aplicado automaticamente à ficha que rolou.
  - `Visao.para(Mesa, String jogadorId, Catalogo) -> Map<String,Object>`:
    - inclui o estado da mesa e `"eu"` (o Jogador, sem token);
    - em cada ficha, `derivados` = `Derivados.calcular(...).paraMapa()`;
    - nunca inclui `senhaHash`, `sal` ou tokens;
    - para quem não é mestre, remove as mensagens `secreta` que não são da própria pessoa;
    - os filtros extras de mapa, NPC e shard entram na Task 16.

- [ ] **Step 1: Testes que falham:**
  - `testeReentrarComMesmoTokenMantemJogador`: `entrar("Kai", null, null)` e depois `entrar("Kai", t, null)` → mesmo `id`.
  - `testeSenhaFazMestre`: mesa criada com a senha "neon" → entrar com "neon" dá `mestre`, com "x" não.
  - `testeRolarPericiaAplicaRuidoDeCromo`: ficha com `mantis` (cromo nas LAMINAS) e dados com 1 no cromo → `ficha.ruido` aumenta e o chat tem uma mensagem `tipo "rolagem"`.
  - `testeJogadorNaoEditaFichaAlheia`: o jogador B atualiza a ficha de A → `AcaoNegada`.
  - `testeAcaoDesconhecidaNegada`: `{tipo:"xyz"}` → `AcaoNegada` com "Ação desconhecida".
  - `testeRolagemSecretaSoParaMestre`: o mestre faz `/rs 3d6`. Na visão do jogador, o chat não a mostra. Na do mestre, sim.
  - `testeChatLimitadoA300`: 350 mensagens → `chat.size() == 300`.
  - `testeAcoesConcorrentesNaoSePerdem`: 8 threads × 50 ações de chat → 400 aplicações e `versao == 400` (com um limite de chat temporário maior no teste, ou contando a `versao`).
  - `testeVisaoNaoVazaSenha`: `Json.escrever(Visao.para(...))` não contém `senhaHash` nem o token.
- [ ] **Step 2:** Rodar. Esperado: falha.
- [ ] **Step 3:** Implementar e registrar.
- [ ] **Step 4:** Rodar. Esperado: passa.
- [ ] **Step 5:** Commit `"mesa: estado, ações e visão"`.

### Task 10: Persistência e gerenciador de mesas

**Files:**
- Create: `servidor/Persistencia.java`, `servidor/GerenciadorMesas.java`
- Test: `servidor/PersistenciaTeste.java`

**Interfaces:**
- Produces:
  - `Persistencia(Path pasta)` com `salvar(Mesa)` (grava `{codigo}.json.tmp` e faz o move atômico), `List<Mesa> carregarTodas()` (ignora arquivos corrompidos e registra um aviso no stderr).
  - `GerenciadorMesas(Persistencia, Catalogo, Dados)`, com:
    - `Mesa criar(String nome, String senha)`: código de 6 caracteres do alfabeto `ABCDEFGHJKMNPQRSTUVWXYZ23456789`, sem repetir;
    - `Optional<Mesa> obter(String codigo)`, sem diferenciar maiúsculas;
    - `void aplicar(String codigo, String token, Map acao)`: resolve o jogador pelo token, chama `Acoes.aplicar`, agenda o salvamento com 1 s de atraso e notifica os ouvintes;
    - `void aoMudar(BiConsumer<Mesa,Long> ouvinte)`;
    - `void salvarTudo()`.

- [ ] **Step 1: Testes que falham:**
  - `testePersistenciaIdaEVolta`: uma mesa com ficha, chat e (depois da Task 14) mapa e névoa → `salvar` e `carregarTodas` dão o mesmo `Json.escrever(m.paraMapa())`. Use uma pasta temporária com `Files.createTempDirectory`.
  - `testeArquivoCorrompidoIgnorado`: um `lixo.json` inválido → `carregarTodas` devolve as outras mesas sem lançar exceção.
  - `testeCodigoUnico`: 200 mesas criadas → 200 códigos distintos, todos com 6 caracteres do alfabeto.
- [ ] **Step 2:** Rodar. Esperado: falha.
- [ ] **Step 3:** Implementar e registrar.
- [ ] **Step 4:** Rodar. Esperado: passa.
- [ ] **Step 5:** Commit `"servidor: persistência"`.

### Task 11: Servidor HTTP, SSE e Main

**Files:**
- Create: `servidor/Servidor.java`, `ApiHandler.java`, `ArquivosEstaticos.java`, `CanaisSse.java`, `cromo/Main.java`
- Create: `src/main/resources/web/index.html` (página mínima "Cromo & Alma no ar" + o aviso fan-made; a Task 12 a substitui)
- Test: `servidor/ServidorTeste.java`

**Interfaces:**
- Produces:
  - `Servidor(int porta, GerenciadorMesas, Catalogo)` com `iniciar()`, `parar()` e `int portaReal()` (a porta 0 é usada nos testes). Usa `Executors.newVirtualThreadPerTaskExecutor()`.
  - Rotas (JSON UTF-8; erros vêm como `{"erro":"..."}` com 400, 403 ou 404):
    - `POST /api/mesas {nome, senhaMestre, nomeJogador}` → `{codigo, token, jogadorId}`. Quem cria é o mestre.
    - `POST /api/mesas/{c}/entrar {nome, token?, senhaMestre?}` → `{token, jogadorId, mestre}`.
    - `POST /api/mesas/{c}/acao {token, acao}` → `{ok:true}`. `AcaoNegada` vira 403, JSON inválido ou campo faltando vira 400.
    - `GET /api/mesas/{c}/eventos?token=...` → `text/event-stream`. Envia `data: <visão JSON>\n\n` na conexão e a cada mudança (com agrupamento de 50 ms), e `: ping\n\n` a cada 15 s.
    - `GET /api/catalogo` → `Catalogo.paraMapa()`.
    - Arquivos estáticos de `web/` e de `livro/`, servidos do classpath com o content-type pela extensão. Bloqueia `..`.
  - `CanaisSse`: canais por mesa e por token. Remove o canal quando dá `IOException`.
  - `Main`:
    - Argumentos `--porta 7077 --dados dados`.
    - Carrega o catálogo e as mesas, inicia o servidor e registra um shutdown hook que chama `salvarTudo()`.
    - Imprime, com o aviso fan-made antes:
      - "Cromo & Alma no ar: http://localhost:7077";
      - os IPs da rede local (`NetworkInterface`);
      - a dica do Tailscale.

- [ ] **Step 1: Testes que falham** (com `java.net.http.HttpClient` contra a porta 0):
  - `testeCriarEntrarEAgir`: criar uma mesa → código. Entrar como jogador → token. `POST acao chat` → 200.
  - `testeJsonInvalidoDaErro400`: corpo `"{"` → 400 com `erro`.
  - `testeAcaoNegadaDa403`: o jogador edita a ficha alheia → 403.
  - `testeSseRecebeEstado`: abre o fluxo, lê a primeira linha `data:` e faz o parse. Ela tem `"codigo"`. Depois de uma ação, chega um segundo `data:` com uma `versao` maior.
  - `testeEstaticoBloqueiaTraversal`: `GET /../build.ps1` → 404.
- [ ] **Step 2:** Rodar. Esperado: falha.
- [ ] **Step 3:** Implementar e registrar.
- [ ] **Step 4:** Rodar `./build.ps1`. Esperado: todos os testes passam e o `cromo-e-alma.jar` é gerado.
- [ ] **Step 5:** Rodar `java -jar cromo-e-alma.jar --porta 7077` em segundo plano. Abrir `http://localhost:7077` no navegador embutido. Esperado: a página com o aviso fan-made.
- [ ] **Step 6:** Commit `"servidor: http, sse e main"`.

---

## Fase 3: Cliente e ficha automática

### Task 12: Cliente base (início, layout, chat e dados)

**Files:**
- Create/replace: `web/index.html`, `web/css/estilo.css`, `web/js/app.js`, `api.js`, `estado.js`, `inicio.js`, `mesa.js`, `chat.js`, `dados-ui.js`

**Interfaces:**
- Produces (JS):
  - `api.js` exporta `criarMesa(nome, senha, nomeJogador)`, `entrarMesa(codigo, nome, senha)`, `acao(obj)` (que lê codigo e token da sessão e mostra o erro como toast) e `conectar(codigo, token, aoEstado)` (`EventSource`, que reconecta sozinho).
  - Sessão no `localStorage` com a chave `cromo.sessao.<codigo>` = `{token, nome}`, mais `cromo.ultimaMesa`.
  - `estado.js` exporta `obter()`, `definir(visao)` e `assinar(fn)`.
  - `mesa.js` monta o layout em grid: esquerda (iniciativa), centro (mapa), direita (abas Ficha, Chat, Livro e Mestre, esta só se `eu.mestre`).
  - `chat.js` mostra a lista e o campo (com Enter enviando; a dica explica `/r 7d6 dif 2 cromo 2` e `/rs`).
  - `dados-ui.js` exporta `renderRolagem(msg)`: dados normais em cinza, de cromo em ciano, acertos destacados, o resumo "4 acertos vs dif 2 → margem 2 ✔", "+1 Ruído" em magenta, e uma animação curta de "glitch" em CSS.
  - O início tem duas colunas, Criar mesa e Entrar, o aviso fan-made fixo no rodapé, e entra sozinho de novo em `cromo.ultimaMesa` se a sessão existir.
- Estilo: fontes do sistema (`"Segoe UI", system-ui`) mais `ui-monospace` para números. Cantos chanfrados com `clip-path`. Nenhuma fonte ou imagem externa.

- [ ] **Step 1:** Implementar os arquivos.
- [ ] **Step 2:** `./build.ps1` e rodar o jar.
- [ ] **Step 3:** No navegador embutido: criar a mesa "Teste" com senha "neon" → a mesa abre. Numa segunda aba, entrar como "Rina" com o código. Enviar `/r 6d6 dif 2 cromo 2` → a rolagem aparece nas duas abas com dados ciano. Recarregar a aba de Rina → ela volta para a mesma mesa como Rina.
- [ ] **Step 4:** Commit `"cliente: início, mesa, chat e dados"`.

### Task 13: Ficha automática e assistente de criação

**Files:**
- Create: `web/js/ficha.js`, `web/js/criacao.js`; Modify: `estilo.css`

**Interfaces:**
- Consumes:
  - as ações `ficha.*`, `rolar.*`, `dano`, `ruido`, `ancora.*`, `adrenalina`, `hack`, `brecha`, `morrendo.testar`, `estabilizar` e `xp.comprar` (Task 9);
  - `GET /api/catalogo` e os `derivados` da visão.
- Produces:
  - `ficha.js` exporta `renderFicha(container, ficha, catalogo, editavel)`, com estas abas:
    - **Principal:** atributos e perícias com o pool calculado e um botão 🎲 em cada (abre um popover para a dificuldade 0–4). Trilha de Ferimentos com caixas por nível, nome do nível e penalidade. Trilha de Ruído de 10 caixas, com as caixas da base hachuradas e o nome da faixa. Adrenalina, Cred, eddies e XP.
    - **Ciberware:** diagrama do corpo como uma lista de partes com espaços ocupados/livres, barra de Capacidade, botão "Instalar" com filtro por parte (o motivo do bloqueio vem do servidor como toast) e "Remover".
    - **Equipamento:** armas com o pool e o dano, botão de ataque com seletor de faixa e cobertura (que define a dificuldade por `Combate.dificuldadeDistancia`, espelhada no JS só para mostrar). Armadura com a integridade.
    - **Netrunning:** RAM atual/máx, quickhacks do deck, campo de ICE e seletor de relógio de rastro.
    - **Âncoras:** nome, laço, Visitar e Lembrar. Mais as cicatrizes.
    - **Notas.**
  - Os campos editáveis salvam com 400 ms de espera via `ficha.atualizar`. Os valores derivados são só leitura e vêm do servidor.
  - `criacao.js` exporta `abrirAssistente(fichaId)`. Os passos são Origem → Arquétipo (opcional, com "Pular") → Atributos (contador "restam N de 9") → Perícias ("restam N de 14") → Âncoras → Talento Pivete → Equipamento. Cada passo mostra os `errosCriacao` do servidor, e "Concluir" só é liberado com a lista vazia.
  - Se o jogador não tem ficha, a aba Ficha mostra "Criar personagem".

- [ ] **Step 1:** Implementar.
- [ ] **Step 2:** `./build.ps1` e rodar.
- [ ] **Step 3:** No navegador:
  - Rina cria uma Solo pelo assistente até "Concluir".
  - Instala `mantis` → a Capacidade e o Ruído base mudam.
  - Rola Lâminas → aparecem dados de cromo.
  - O mestre aplica `dano` de 6 → a trilha marca as caixas, o nível muda e os pools caem.
  - Rina tenta instalar um segundo SO → aparece um toast de bloqueio.
  - A aba do mestre vê e edita a ficha de Rina.
- [ ] **Step 4:** Commit `"cliente: ficha automática e criação"`.

---

## Fase 4: Mapa

### Task 14: Mapa, tokens, névoa e iniciativa (servidor)

**Files:**
- Create: `mesa/Mapa.java`, `Token.java`, `Npc.java`, `Iniciativa.java`; Modify: `Acoes.java`, `Mesa.java`
- Test: `mesa/MapaTeste.java`

**Interfaces:**
- Produces:
  - `class Mapa`:
    - `String id, nome; int largura, altura; int[] celulas; int[] pisos; boolean[] revelado; List<Map<String,Object>> rotulos`;
    - `Deque<List<int[]>> desfazer` (máx. 20, sem persistir);
    - códigos de célula: `0 vazio, 1 piso, 2 parede, 3 meia cobertura, 4 cobertura total, 5 porta fechada, 6 porta aberta, 7 perigoso`.
    - `Mapa.novo(nome, l, a)`: limita l e a a 10–80, padrão 40×30.
  - `class Token { id, mapaId, tipo /*pc|npc*/, refId, nome, cor; int x, y; boolean oculto }`.
  - `class Npc { id, ameacaId, nome; int ferimentos, caixasTotal, blindagem; boolean caido; String notas }`, com `Npc.de(Ameaca)`. O dano em NPC subtrai a blindagem e ele fica `caido` quando `ferimentos ≥ caixasTotal`. Capangas têm `caixasTotal 3`, que na escala reduzida equivale a "cai em Grave".
  - `class Iniciativa { List<String> ordem /*tokenIds*/; int indice; int rodada; }`.
  - Novas ações:
    - `mapa.criar {nome, largura, altura}` e `mapa.exemplo {indice}` (mestre);
    - `mapa.ativar {mapaId}` (mestre);
    - `mapa.pintar {mapaId, celulas:[[x,y,codigo,piso?],...]}` (mestre; empilha um desfazer);
    - `mapa.desfazer {mapaId}` e `mapa.rotulo {mapaId,x,y,texto}` (mestre);
    - `porta.alternar {mapaId,x,y}`: qualquer jogador adjacente (distância de Chebyshev ≤ 1) ao próprio token, ou o mestre;
    - `nevoa.pintar {mapaId, celulas:[[x,y],...], revelar}` (mestre);
    - `token.criar {mapaId, tipo, refId, x, y}`: o jogador cria só o token da própria ficha, e o mestre cria qualquer um (para NPC, `refId` é o `ameacaId`, que gera um `Npc`);
    - `token.mover {tokenId, x, y}`: o dono ou o mestre. Fora dos limites é negado. Um jogador não entra em parede nem em porta fechada ("Caminho bloqueado");
    - `token.remover` e `token.ocultar` (mestre);
    - `npc.dano {npcId, bruto}` (mestre);
    - `iniciativa.montar {}` (mestre): tokens do mapa ativo ordenados por Reflexos (da ficha ou da ameaça), depois Frieza, depois d6;
    - `iniciativa.avancar {}`: o mestre ou o jogador da vez. Faz `indice++` e, ao dar a volta, `rodada++`. Ao entrar a vez de um PC, chama `Netrunning.recuperar` e, se ele estiver Morrendo, solta a mensagem de sistema "X precisa rolar Morrendo". Relógios com `contagemPorTurno` diminuem (Trauma Team, Task 16).
    - `iniciativa.limpar` (mestre).

- [ ] **Step 1: Testes que falham:**
  - `testePintarEDesfazer`: pintar (2,3) como parede e depois desfazer → a célula volta a 0. Só guarda 20 desfazeres.
  - `testeJogadorBloqueadoPorParede`: mover para uma célula de parede → `AcaoNegada("Caminho bloqueado")`. O mestre consegue.
  - `testeMoverForaDoMapaNegado`: (−1,0) → negado.
  - `testePortaSoAdjacente`: um jogador longe da porta → negado. Adjacente → alterna entre 5 e 6.
  - `testeIniciativaOrdemEVolta`: tokens com Reflexos 4, 2 e 3 → ordem [4,3,2]. Três avanços → `rodada 2`, `indice 0`.
  - `testeNpcCapangaCai`: capanga com blindagem 0 e `npc.dano` 2 → ainda de pé. Mais `npc.dano` 1 → `caido`.
  - `testeMapaExemplo`: `mapa.exemplo 0` cria o mapa com as dimensões do JSON.
- [ ] **Step 2:** Rodar. Esperado: falha.
- [ ] **Step 3:** Implementar, incluir mapas, tokens, npcs e iniciativa em `Mesa.paraMapa/deMapa` e registrar.
- [ ] **Step 4:** Rodar. Esperado: passa, incluindo `testePersistenciaIdaEVolta` com mapa e névoa.
- [ ] **Step 5:** Commit `"mesa: mapa, tokens, névoa e iniciativa"`.

### Task 15: Mapa, editor e iniciativa (cliente)

**Files:**
- Create: `web/js/mapa.js`, `web/js/editor-mapa.js`, `web/js/iniciativa.js`

**Interfaces:**
- Produces:
  - `mapa.js` exporta `montarMapa(canvas)`:
    - desenha piso, paredes (neon ciano), cobertura (meia tracejada, total sólida), portas, perigo (listras magenta) e rótulos;
    - tokens como círculos com a inicial e um anel de ferimento (verde → vermelho), com o token da vez pulsando;
    - névoa: para o jogador, as células não reveladas ficam pretas e as que chegam vazias do servidor também; para o mestre, ficam escuras a 50%;
    - zoom com a roda, pan com o botão do meio ou com espaço + arrastar;
    - arrastar o próprio token chama `token.mover`, e um erro devolve o token ao lugar;
    - **régua**: botão direito + arrastar mostra as casas e a faixa (`curta|média|longa|extrema`, as mesmas regras de `faixaPorDistancia`) e a cobertura da célula de destino.
    - Ao soltar a régua sobre um token inimigo com uma arma selecionada na ficha, sugere "Atacar (dif N)".
  - `editor-mapa.js` (só mestre) é uma barra de ferramentas com piso, parede, meia, total, porta, perigo, borracha, rótulo, névoa revelar/esconder (pincel 1 ou 3×3), desfazer e mapas de exemplo. O traço do pincel junta as células e envia **um** `mapa.pintar` ao soltar o mouse.
  - `iniciativa.js` mostra a lista com rodada, nome e indicador de ferimento, e os botões Montar, Avançar e Limpar (o Avançar também aparece para o jogador da vez).

- [ ] **Step 1:** Implementar.
- [ ] **Step 2:** `./build.ps1` e rodar.
- [ ] **Step 3:** No navegador:
  - O mestre desenha um beco com paredes e uma caixa de cobertura e revela metade com a névoa.
  - A aba de Rina vê só a metade revelada.
  - Rina cria o próprio token e move. Tentar atravessar uma parede o faz voltar.
  - A régua mostra "8 casas · média".
  - O mestre monta a iniciativa com um NPC Maelstrom e avança 3 vezes → a rodada 2 aparece.
- [ ] **Step 4:** Commit `"cliente: mapa, editor e iniciativa"`.

---

## Fase 5: Ferramentas do mestre

### Task 16: Shards, gigs, braindance, relógios e filtros de visão (servidor)

**Files:**
- Create: `mesa/Shard.java`, `Relogio.java`, `GeradorGig.java`; Modify: `Acoes.java`, `Visao.java`
- Test: `mesa/MestreTeste.java`

**Interfaces:**
- Produces:
  - `class Shard { id, titulo, texto; List<String> destinatarios; long quando }`.
  - `class Relogio { id, nome; int segmentos, preenchidos; boolean oculto; int contagemPorTurno /*0 = não conta*/ }`.
  - `GeradorGig.gerar(Dados, Map gigs, String distrito, int cred) -> Map {fixer, cliente, alvo, local, complicacao, pagamento}`. Pagamento = `500 × (cred + 1) + 100 × d6`. Sem distrito, sorteia um.
  - Ações, todas só do mestre exceto onde dito:
    - `shard.criar {titulo, texto}` e `shard.entregar {shardId, jogadorIds}`; a entrega gera uma mensagem de sistema só para os destinatários;
    - `gig.gerar {distrito}`: publica no chat como mensagem secreta do mestre;
    - `bd.criar {titulo, camadas}`;
    - `relogio.criar {nome, segmentos, oculto}` e `relogio.avancar {relogioId, n}`; o avanço pode vir de `hack` também;
    - `trauma.chamar {fichaId, local}`: o jogador dono pode chamar. Cria um relógio "Trauma Team: X" com `contagemPorTurno` = turnos da chegada, ou envia a mensagem "A Trauma Team não entra aqui";
    - `calor.definir {valor 0–5}` e `cred.definir {valor 0–10}`.
  - Filtros de `Visao.para` para quem não é mestre:
    - **Mapa:** nas células não reveladas, `celulas` e `pisos` viram 0 e os rótulos dessas células somem.
    - **Tokens:** os `oculto` ou em célula não revelada são removidos.
    - **NPCs:** só ficam `{id, nome, nivel /*texto*/ , caido}`.
    - **Shards:** só os entregues ao jogador.
    - **Relógios:** os `oculto` são removidos.
    - **Cenas de BD:** só o título e as pistas já reveladas.
    - **Gigs:** as mensagens secretas já são filtradas (Task 9).

- [ ] **Step 1: Testes que falham:**
  - `testeVisaoFiltraNevoaSegredosEShards`. Montagem: um mapa com parede em (5,5) não revelada, um token NPC em (5,5), um shard entregue só a A, um relógio oculto e uma cena de BD com 2 pistas e 1 revelada. Na visão de B:
    - a célula (5,5) vale 0;
    - não aparece o token;
    - não aparece o shard;
    - não aparece o relógio;
    - a cena mostra 1 pista;
    - o NPC aparece sem `blindagem`.
    - Na visão de A aparece o shard. A visão do mestre mostra tudo.
  - `testeGigPagamento`: cred 2, d6=3 → 1800. Todos os campos estão preenchidos.
  - `testeTraumaRelogio`: plano Ouro, local "Watson", d6=4 → relógio com `contagemPorTurno 4`. Avançar a iniciativa 4 vezes → mensagem "Trauma Team chegou". Local "Dogtown" → mensagem de recusa e nenhum relógio.
  - `testeHackAvancaRelogio`: `hack` com `relogioId` → `preenchidos` sobe conforme o rastro. Cheio → mensagem de sistema "Rastro completo".
- [ ] **Step 2:** Rodar. Esperado: falha.
- [ ] **Step 3:** Implementar, persistir os campos novos e registrar.
- [ ] **Step 4:** Rodar. Esperado: passa.
- [ ] **Step 5:** Commit `"mesa: ferramentas do mestre e filtros"`.

### Task 17: Painel do mestre e shards do jogador (cliente)

**Files:**
- Create: `web/js/mestre.js`; Modify: `mesa.js`, `ficha.js`

**Interfaces:**
- Produces:
  - `mestre.js` monta a aba **Mestre** com estas seções:
    - **Bestiário:** filtro por facção e nível. Arrastar ou clicar em "Pôr no mapa" cria um token NPC no centro da vista. Clicar num NPC abre o bloco completo e o botão de dano.
    - **Shards:** um editor (título e texto com Markdown) e a entrega com checkboxes de jogadores.
    - **Gigs:** seletor de distrito e "Gerar". O resultado aparece em cartão e é registrado no chat secreto.
    - **Braindance:** um formulário de cena com três camadas e pistas com dificuldade.
    - **Relógios:** criar, avançar e ocultar, com os relógios visíveis aparecendo para todos acima do chat como segmentos.
    - **Grupo:** Calor (estrelas 0–5), Cred do grupo e "Nova sessão" (renova a adrenalina).
  - A aba Ficha do jogador ganha a seção **Shards recebidos**, com uma notificação piscando quando chega um novo, e **Braindance**, com as cenas disponíveis e um botão de rolar por camada.

- [ ] **Step 1:** Implementar.
- [ ] **Step 2:** `./build.ps1` e rodar.
- [ ] **Step 3:** No navegador, o mestre:
  - entrega um shard a Rina, e só a aba dela o recebe;
  - gera uma gig em Watson;
  - cria um relógio visível "Alarme 6", que aparece para Rina;
  - cria uma cena de BD. Rina rola Visual e as pistas aparecem nas duas abas;
  - define o Calor 3.
- [ ] **Step 4:** Commit `"cliente: painel do mestre"`.

---

## Fase 6: Livro

### Task 18: Leitor do livro e botões de rolagem

**Files:**
- Create: `web/js/markdown.js`, `web/js/livro.js`, `src/main/resources/livro/indice.json`
- Create: `src/test/js/markdown.test.mjs`, executado por `node` se ele existir; o `build.ps1` pula esse teste com um aviso quando não há `node`.

**Interfaces:**
- Produces:
  - `markdown.js` exporta `render(md) -> string HTML`. Cobre:
    - títulos `#` a `####` com âncoras (`id` slug sem acento);
    - parágrafos, **negrito**, *itálico*, `código`;
    - listas `-` e `1.`, tabelas com `|`, citações `>`, `---`;
    - links `[t](#capitulo/ancora)`;
    - `[[rolar 6d6 dif 2 cromo 1]]` → `<button class="rolar" data-cmd="6d6 dif 2 cromo 1">`;
    - `:::spoiler Título … :::` → `<details>`;
    - `:::quadro … :::` → um box de destaque.
    - Escapa HTML do texto.
  - `indice.json` = `[{arquivo, titulo}]` dos capítulos 00–17.
  - `livro.js` exporta `montarLivro(container)`:
    - sumário lateral e busca (por texto em todos os capítulos carregados, com os resultados mostrando o capítulo e um trecho);
    - navegação por hash `#livro/<arquivo>/<ancora>`;
    - botão "tela cheia";
    - o botão `.rolar` envia `chat {texto:"/r " + cmd}`.

- [ ] **Step 1: Teste que falha** (`markdown.test.mjs`): `render("# Olá\n[[rolar 3d6 dif 1]]")` contém `id="ola"` e `data-cmd="3d6 dif 1"`. `render("<script>")` não contém `<script>`. Uma tabela de 2 colunas gera `<table>`.
- [ ] **Step 2:** `node src/test/js/markdown.test.mjs`. Esperado: falha.
- [ ] **Step 3:** Implementar `markdown.js`, `livro.js` e o `indice.json` (com capítulos placeholder de uma linha). Ligar o teste JS no `build.ps1`.
- [ ] **Step 4:** Rodar. Esperado: passa. No navegador, um botão de rolagem do livro rola no chat.
- [ ] **Step 5:** Commit `"livro: leitor e rolagens"`.

### Task 19: Conteúdo do livro: mundo (capítulos 00 a 07)

**Files:**
- Create/replace: `livro/00-aviso.md`, `01-bem-vindo.md`, `02-linha-do-tempo.md`, `03-o-mundo.md`, `04-night-city.md`, `05-corporacoes.md`, `06-gangues-e-nomades.md`, `07-tecnologia.md`

**Requisitos de conteúdo** (fonte: o dossiê e a pesquisa; tudo reescrito com palavras próprias):
- **00:** o aviso fan-made completo (não oficial, sem fins comerciais, marcas pertencem aos donos, sem arte oficial). Créditos a Mike Pondsmith e à CD Projekt RED como criadores do universo.
- **01:** o que é o jogo, o tom letal, a mesa como livro e VTT, o "Pool de Rua" resumido em um quadro e as ferramentas de segurança (linhas e véus, cartão X).
- **02:** a tabela da linha do tempo de 1916 a 2080+. Os eventos de 2075 para frente ficam em `:::spoiler`.
- **03:** NUSA e Free States, a Guerra da Unificação, eddies, a Lua e o Japão.
- **04:** a história e o governo de Night City. Os seis distritos e seus subdistritos, cada um com clima, facções, um fixer fictício, três ganchos de gig e um perigo típico. Mais Dogtown e as Badlands. O cânone (Rogue, Afterlife etc.) aparece como referência narrativa.
- **05:** Arasaka (com a família e as facções Kiji, Taka e Hato), Militech, Kang Tao, a tabela das outras corporações e "como usar no jogo".
- **06:** uma ficha de cada gangue (território, membros, estilo, o que querem, como reagem a mercenários) e os nômades (Aldecaldos, Wraiths, Snake Nation).
- **07:** ciberware e ciberpsicose (com ligação à regra do cap. 11), braindance, a Net, o DataKrash, o Blackwall, Soulkiller, engramas, Mikoshi, o Relic e a tecnologia do dia a dia.
- Meta de cerca de 12 mil palavras. Cada capítulo de lore termina com um quadro **"Na mesa"** dizendo como aquilo vira jogo.

- [ ] **Step 1:** Escrever os capítulos e atualizar o `indice.json`.
- [ ] **Step 2:** `./build.ps1`, abrir o livro no navegador e conferir o sumário, a busca ("Maelstrom" acha os capítulos 04 e 06), os spoilers recolhidos e as tabelas renderizadas.
- [ ] **Step 3:** Commit `"livro: capítulos do mundo"`.

### Task 20: Conteúdo do livro: regras, mestre e referência (capítulos 08 a 17)

**Files:**
- Create/replace: `livro/08-criacao.md`, `09-regras-basicas.md`, `10-combate.md`, `11-ciberpsique.md`, `12-netrunning.md`, `13-equipamento.md`, `14-guia-do-mestre.md`, `15-ameacas.md`, `16-modulo-engrama.md`, `17-glossario.md`

**Requisitos:**
- Cada regra do spec §6 aparece no capítulo correspondente com os números exatos e pelo menos um exemplo de jogo com o botão `[[rolar …]]`.
- O capítulo 13 é **gerado a partir dos catálogos**. A Task 20 inclui `cromo.regras.GeradorLivro` (main auxiliar chamado pelo `build.ps1` antes do jar), que escreve as tabelas de armas, armaduras, implantes por parte, quickhacks e talentos em `out/classes/livro/13-equipamento.md`, a partir de um cabeçalho fixo `livro/13-equipamento.cabecalho.md`. O capítulo 15 é gerado do mesmo jeito a partir de `ameacas.json`. Assim o livro nunca diverge do que a ficha calcula.
- O capítulo 14 traz:
  - como montar gigs (com a tabela, que referencia o gerador);
  - Calor e NCPD/MaxTac;
  - a tabela de consequências do Blackwall;
  - o uso de Âncoras e Surtos na trama;
  - as três eras de campanha;
  - uma gig pronta de uma sessão em Watson.
- O capítulo 16 é o Módulo Engrama completo (§6.14).
- O capítulo 17 é o glossário do dossiê ampliado com os termos do sistema (Pool de Rua, Margem, Ruído, Âncora, Rastro).
- Teste: `GeradorLivroTeste.testeTabelaContemTodasAsArmas` verifica que o Markdown gerado contém o nome de cada arma do catálogo.

- [ ] **Step 1:** Escrever `GeradorLivroTeste` (falha), implementar `GeradorLivro`, ligá-lo no `build.ps1` e rodar até passar.
- [ ] **Step 2:** Escrever os capítulos.
- [ ] **Step 3:** `./build.ps1` e, no navegador, conferir os capítulos 13 e 15 com as tabelas completas e os botões de rolagem funcionando no capítulo 10.
- [ ] **Step 4:** Commit `"livro: regras, mestre e referência"`.

---

## Fase 7: Acabamento

### Task 21: Acabamento, guia de hospedagem e teste completo

**Files:**
- Create: `README.md`, `COMO-JOGAR.md`; Modify: `estilo.css` e o que o teste revelar.

**Requisitos:**
- **`COMO-JOGAR.md`**, em passo a passo para iniciante:
  - (1) rodar o `build.ps1` ou usar o jar pronto;
  - (2) clicar duas vezes no `iniciar.bat`;
  - (3) instalar o Tailscale e convidar os amigos;
  - (4) passar o link `http://<ip-tailscale>:7077` e o código;
  - (5) a alternativa playit.gg;
  - (6) onde ficam os dados e como fazer backup.
- **`README.md`**: o aviso fan-made, o que é, como compilar e a estrutura.
- **Teste completo** no navegador embutido com duas abas (mestre e jogador), cobrindo uma sessão:
  - criar a mesa;
  - o jogador cria uma Netrunner pelo assistente;
  - o mestre carrega o mapa de exemplo "bar", põe 3 capangas Tyger Claws e monta a iniciativa;
  - o jogador hackeia com relógio de rastro;
  - um ataque com régua e cobertura;
  - o dano leva a Morrendo e entra a Trauma Team;
  - entrega de shard;
  - leitura do livro com rolagem;
  - reiniciar o servidor e confirmar que tudo voltou.
- Corrigir tudo que quebrar. Cada correção de regra ganha antes um teste Java que falha.

- [ ] **Step 1:** Escrever os documentos.
- [ ] **Step 2:** Executar o roteiro completo e anotar as falhas.
- [ ] **Step 3:** Corrigir (com teste primeiro para regras e servidor) e repetir o roteiro até ele passar limpo.
- [ ] **Step 4:** `./build.ps1`. Esperado: todos os testes passam e o jar é gerado.
- [ ] **Step 5:** Commit `"acabamento e guia de hospedagem"`.
