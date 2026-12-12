# Cromo & Alma: design do sistema

*RPG de mesa fan-made ambientado no universo de Cyberpunk 2077, com livro e mesa virtual (VTT) no mesmo programa.*
Data: 2026-12-11. Status: aguardando aprovação.

---

## 1. Intenção

O Roberto quer jogar online com amigos um RPG próprio ambientado no universo de Cyberpunk 2077: Night City, corporações, gangues, ciberware, a Net e o Blackwall. A ideia é um produto que funcione ao mesmo tempo como **livro** e como **mesa virtual**. O livro contextualiza o mundo e as regras. A mesa traz fichas que calculam tudo sozinhas, dados compartilhados, um mapa com editor e ferramentas para o mestre.

Este é um **projeto fan-made, não oficial e sem fins comerciais**, e isso aparece com clareza na tela inicial, no livro e no README.

## 2. Objetivos, não-objetivos e anti-objetivos

**Objetivos**
- Ter um sistema de regras **original** (rolagem, combate, ciberpsique, netrunning, investigação) que transmita o clima letal e tenso de Edgerunners.
- Escrever um livro em português que cubra o universo inteiro do dossiê: cronologia, Night City e distritos, Dogtown, Badlands, corporações, gangues, tecnologia, glossário. Ele também traz as regras e o guia do mestre.
- Ter uma mesa online em que os amigos só abrem um link no navegador, sem instalar nada.
- Ter fichas automáticas: o jogador preenche as escolhas, a ficha calcula pools, capacidade, RAM, ferimentos e ruído, e um clique rola os dados para todos verem.
- Ter um editor de mapa dentro da mesa (paredes, cobertura, portas, terreno), com tokens, névoa de guerra e iniciativa.

**Não-objetivos (versão 1)**
- Áudio e vídeo (o grupo usa Discord para isso).
- Celular como plataforma principal (o foco é o computador; no celular deve abrir, mas sem prioridade).
- Visão automática por linha de visada (a névoa é revelada pelo mestre).
- Contas de usuário ou segurança forte (é uma mesa entre amigos; ver §8).

**Anti-objetivos (coisas que tornariam o projeto um fracasso mesmo funcionando)**
- Copiar regras do Cyberpunk RED/2020 (a mecânica de d10 + STAT + skill contra DV, os papéis com habilidade especial, o SP com ablação, a humanidade com EMP) ou de qualquer outro jogo.
- Usar arte, logos, fontes ou a interface oficiais, ou se apresentar como produto oficial.
- Transformar personagens canônicos (V, Johnny, Lucy, David etc.) em fichas jogáveis ou em blocos de estatística. Eles aparecem só como referência de mundo.
- Ficha que exige conta manual. Se o jogador precisa somar algo na mão, a ficha falhou.
- Exigir instalação dos jogadores.

## 3. Restrições

- **Plataforma:** o servidor é em Java. O Java 27 já está instalado no PC do host. O código é compilado com `--release 21` para rodar em qualquer Java 21 ou mais novo.
- **Sem dependências externas:** não há Maven, Gradle nem bibliotecas baixadas. O projeto usa só o JDK: `com.sun.net.httpserver`, JSON próprio e testes com um executor próprio. O build é um script `build.ps1` (javac + jar).
- **Cliente:** HTML, CSS e JavaScript puro, sem etapa de build, servidos pelo próprio `.jar`.
- **Idioma:** português do Brasil em tudo. Termos do universo ficam no original quando o cânone os usa (netrunner, fixer, eddies, braindance, Sandevistan).
- **Lore:** tudo é resumido com palavras próprias a partir do dossiê e de pesquisa. Não há trechos copiados de wikis ou do jogo.
- **Nível técnico do usuário:** iniciante. Rodar e hospedar tem que ser um passo a passo concreto, com um arquivo `iniciar.bat` para clicar duas vezes.

## 4. Abordagens consideradas

| Abordagem | Prós | Contras | Decisão |
|---|---|---|---|
| **A. Servidor Java + navegador** | Usa Java; amigos só abrem um link; tudo num lugar | Host precisa deixar o PC ligado e expor a porta (Tailscale/playit) | **Escolhida pelo usuário** |
| B. App desktop JavaFX | Tudo em Java | Todos instalam Java e o app; atrito de rede e firewall; interface mais pobre | Descartada |
| C. Módulo para Owlbear Rodeo/Foundry | Mapa pronto | Sem Java; preso à plataforma; Foundry é pago | Descartada |

## 5. Decisões do usuário

1. Jogo **online com amigos**.
2. Arquitetura **A: Java + navegador**.
3. Combate **letal e tenso**.
4. Mapas feitos num **editor dentro da mesa** (não por upload de imagem).
5. Núcleo de regras como apresentado: pool de d6, dados de cromo, ruído e âncoras, cinco atributos, origens, árvores de talentos e os subsistemas. Aceito sem correções.

---

## 6. Regras (especificação)

### 6.1 Rolagem: o Pool de Rua
- **Pool** = Atributo + Perícia ± modificadores, rolado em d6.
- Cada **5 ou 6 é um acerto**.
- **Dificuldade** é o número de acertos necessários: 1 rotina, 2 difícil, 3 extremo, 4 lendário. Para coisas triviais não se rola.
- **Margem** = acertos − dificuldade. Ela é gasta em efeitos (+1 dano por ponto no combate, silêncio, rapidez, informação extra).
- Pool menor que 1 é uma **rolagem desesperada**: rola 1 dado e só o 6 acerta.
- **Testes resistidos** comparam acertos. Quem tiver mais vence, e o empate favorece quem defende.
- Falha com **zero acertos**: o mestre introduz uma complicação.

### 6.2 Dados de Cromo
- Um implante com **Cromo N** transforma N dados do pool (sem somar) em dados de cromo. Na interface eles aparecem em ciano.
- No dado de cromo, **6 vale 2 acertos** e **1 gera +1 Ruído**.
- Alguns implantes também somam dados ao pool. Isso vem especificado no catálogo.

### 6.3 Adrenalina
- O personagem tem pontos de Adrenalina iguais à **Frieza**, que se renovam a cada sessão.
- Gastar 1 permite uma de duas coisas: rerolar todos os dados que não acertaram, ou, logo depois de receber dano, reduzir esse dano em 2.

### 6.4 Atributos e perícias
- **Atributos (1–6):** Corpo, Reflexos, Técnica, Intelecto, Frieza.
- **Perícias (0–5)**, quatro por atributo:
  - Corpo: Atletismo, Briga, Intimidação, Resistência
  - Reflexos: Armas de Fogo, Lâminas, Esquiva, Pilotagem
  - Técnica: Engenharia, Medicina, Demolição, Segurança
  - Intelecto: Netrunning, Investigação, Conhecimento, Percepção
  - Frieza: Furtividade, Lábia, Sangue-frio, Manha
- A perícia é rolada com o atributo do grupo dela. O mestre pode trocar o atributo quando fizer sentido narrativo (ex.: Intimidação com Frieza).

### 6.5 Criação de personagem
1. **Origem:** Nômade, Garoto de Rua ou Corpo. Cada uma dá +1 em duas perícias fixas, um **Contato**, uma **Dívida** (gancho de história) e um equipamento inicial.
2. **Atributos:** todos começam em 1, há 9 pontos para distribuir e o máximo na criação é 4.
3. **Perícias:** 14 pontos para distribuir, com máximo 3 na criação.
4. **Âncoras:** três âncoras (pessoas, lugares ou memórias), cada uma com Laço 2.
5. **Talento inicial:** 1 talento de tier Pivete.
6. **Equipamento:** um pacote do arquétipo ou €$ 2.000 para comprar livremente.
7. **Arquétipos prontos** (Solo, Netrunner, Técnico, Nômade, Rockeiro, Fixer) são predefinições que preenchem os passos 2, 3, 5 e 6. São só um atalho, não classes.

### 6.6 Valores derivados (a ficha calcula)
- **Caixas por nível de ferimento** = 1 + ⌊Corpo/2⌋.
- **Capacidade de ciberware** = 10 + (Corpo + Técnica) × 3.
- **Ruído base** = ⌊capacidade usada / 10⌋.
- **Adrenalina** = Frieza.
- **Ordem de iniciativa** = Reflexos (desempate por Frieza e depois por d6).
- **RAM** = valor do cyberdeck + ⌊Intelecto/2⌋.
- **Pool de cada perícia** e **pool de ataque de cada arma**.
- **Penalidade de ferimento atual**, aplicada automaticamente a todos os pools.

### 6.7 Combate letal
- **Turno:** 1 movimento (6 casas) + 1 ação.
- **Iniciativa fixa** pela ordem de Reflexos. Emboscadores agem primeiro. Sandevistan e Kerenzikov dão ações extras com custo em Ruído (ver catálogo).
- **Ataque à distância:** Reflexos + Armas de Fogo contra uma dificuldade definida pela distância (curta 1, média 2, longa 3, extrema 4). **Cobertura** soma: meia +1, total +2. A margem vira dano.
- **Corpo a corpo:** Reflexos + Lâminas (ou Corpo + Briga) contra Reflexos + Esquiva (resistido). A diferença vira margem.
- **Dano final** = dano base da arma + margem − Blindagem, com mínimo 0.
- **Trilha de ferimentos:** cinco níveis (Arranhado, Ferido, Grave, Crítico, Morrendo), cada um com **1 + ⌊Corpo/2⌋ caixas**. Cada ponto de dano marca uma caixa.
- **Penalidade:** Ferido −1 dado, Grave −2, Crítico −3. Quem está em **Morrendo** não age, só rasteja.
- **Blindagem:** valor 1–4. A **Integridade** da armadura = Blindagem × 3 caixas. Cada ataque que a armadura reduz marca 1 caixa, e com a integridade zerada a blindagem vale 0 até ser consertada (Técnica + Engenharia).
- **Quando o dano chega ao fim da trilha:** o personagem entra em Morrendo ao marcar a primeira caixa desse nível. Se ainda sobrar dano depois de marcar a última caixa de Morrendo, ele **morre na hora**.
- **Distância no mapa:** até 6 casas é curta, até 15 é média, até 30 é longa e acima disso é extrema.
- **Morrendo:** no início de cada turno, o personagem rola Corpo (sem perícia) contra uma dificuldade igual ao número de turnos em que já está morrendo. Uma falha é a morte. Para **estabilizar**, alguém rola Técnica + Medicina com dificuldade 2 (1 com kit médico).
- **Trauma Team:** o plano Prata chega em 1d6+2 turnos, o Ouro em 1d6 e o Platina em 1d3. Não funciona em Dogtown nem nas Badlands. A mesa automatiza a contagem.
- **Capangas (NPCs menores):** têm só 3 caixas no total e caem ao chegar em Grave.

### 6.8 Ciberpsique: Ruído e Âncoras
- **Trilha de Ruído** com 10 caixas. O Ruído base (do ciberware) fica preenchido de forma permanente.
- **Faixas:**
  - 0–3, Estável.
  - 4–6, Estática: −1 dado em testes de Frieza e sociais.
  - 7–9, Distorção: −2 nesses testes, e o mestre pode impor um tique dissociativo por cena.
  - 10, Surto: o mestre controla o personagem por uma cena. Depois o Ruído volta para 6 e o personagem ganha uma **Cicatriz** (uma marca narrativa permanente, com +1 no Ruído base).
- **Fontes de Ruído:** 1 em dado de cromo, uso de Sandevistan, Berserk ou Kerenzikov, contra-ataque de ICE, trauma narrativo (decisão do mestre).
- **Âncoras:** são três, com Laço de 1 a 3.
  - No tempo livre, *visitar* uma âncora limpa Laço × 2 de Ruído (nunca abaixo do base).
  - Numa crise, *lembrar-se* dela limpa 3 de Ruído na hora, mas o Laço cai 1.
  - Uma âncora com Laço 0 está perdida, o que dá +1 permanente no Ruído base.
  - O mestre pode ameaçar âncoras na trama.

### 6.9 Ciberware
- **Espaços por parte do corpo:** Córtex Frontal 3, Ótica 1, Sistema Operacional 1, Esqueleto 2, Sistema Nervoso 2, Circulatório 3, Imunológico 2, Tegumentar 2, Mãos 1, Braços 1, Pernas 1.
- **Cada implante tem:** nome, parte, custo de **Capacidade**, preço em €$, efeito, e Cromo N e/ou bônus quando houver.
- **Sistema Operacional:** só um por personagem. As opções são um **Cyberdeck** (RAM e espaços de quickhack), um **Sandevistan** (1 ação extra no turno, +1 Ruído, recarga de 3 turnos) ou um **Berserk** (+2 dados em Corpo e na Briga por 3 turnos, ignora a penalidade de ferimento, +2 Ruído).
- **Kerenzikov** (Sistema Nervoso) permite uma esquiva reativa contra ataques à distância (Reflexos + Esquiva, com a margem reduzindo o dano) e gera +1 Ruído.
- **Catálogo inicial:** cerca de 40 implantes, entre eles os icônicos do universo (Mantis Blades, Braços Gorila, Monofio, Lançador de Projéteis, ópticas Kiroshi, armadura subdérmica, tendões reforçados).
- A ficha **bloqueia** instalar além dos espaços ou da Capacidade e recalcula o Ruído base.

### 6.10 Netrunning: Corrida de Rastro
- **RAM:** o máximo vem do deck + ⌊Intelecto/2⌋, e ela recupera 2 por turno.
- **Quickhack:** é uma ação. O runner rola Intelecto + Netrunning contra o **ICE do alvo** (dificuldade 1–4) e gasta RAM.
- **Categorias:**
  - Furtivo: Ping, Laço de Câmera, Distração.
  - Controle: Cegar, Travar Arma, Interferir Comunicação.
  - Combate: Curto-Circuito, Superaquecer, Contágio.
  - Supremo: Apagão Sináptico, Surto Induzido, Detonação.
  - Todos com nomes e efeitos próprios.
- **Rastro:** cada rede ou alvo tem um relógio de **Rastro** de 6 segmentos, e cada quickhack avança o relógio em 1 a 3. Com o relógio cheio, o alvo localiza o runner. Nessa hora, o ICE contra-ataca (dano neural ou Ruído), todos os hostis sabem a posição dele e o mestre pode acionar a NetWatch.
- **Brecha:** uma ação de Intelecto + Netrunning. Cada acerto reduz em 1 o custo de RAM dos próximos hacks naquela rede até o fim da cena, mas a Brecha também avança o Rastro em 1.
- **Blackwall:** é uma regra narrativa. Mexer nele gera Ruído alto e consequências escolhidas pelo mestre (tabela própria no guia do mestre).

### 6.11 Investigação por Braindance
- O mestre cria uma **cena de BD** com três camadas (Visual, Áudio e Térmica), cada uma com pistas ordenadas, com dificuldade própria.
- O jogador rola Intelecto + Investigação por camada, e cada acerto revela a próxima pista daquela camada.
- A mesa automatiza tudo: o mestre cadastra a cena, o jogador rola e as pistas aparecem para o grupo.

### 6.12 Street Cred, reputação, Calor e economia
- **Street Cred** vai de 0 a 10. Ela libera gigs melhores e talentos de tier mais alto (Mercenário a partir de 3, Veterano a partir de 6, Lenda a partir de 9).
- **Reputação por facção:** de −3 a +3 com cada gangue e corporação relevante.
- **Calor** (0–5, interesse da NCPD):
  - 1: patrulha.
  - 3: viaturas e drones.
  - 5: MaxTac.
  - Cai 1 por dia sem crimes visíveis.
- **Eddies (€$):**
  - Estilo de vida mensal: Rua €$0 (com penalidades), Cápsula €$500, Megabloco €$1.500, Corpo €$5.000.
  - Pagamento de gig por nível de Cred.

### 6.13 Progressão
- Cada sessão dá 1 a 3 **XP**.
- **Custos:**
  - Perícia: novo nível × 2.
  - Atributo: novo nível × 5.
  - Talento: 4 XP.
- **Talentos** ficam em cinco árvores (uma por atributo), com cerca de 8 talentos cada e tiers Pivete, Mercenário, Veterano e Lenda.
- **Exigências por tier:** atributo ≥ 2, 3, 4 e 5 respectivamente, mais o Street Cred da §6.12.

### 6.14 Módulo opcional: Engrama
- Uma mente digital divide o corpo com o personagem. Ela é jogada por outro jogador ou pelo mestre.
- Tem ficha reduzida: Intelecto e Frieza, três perícias e a trilha de **Integração** (0–10).
- Cada vez que o engrama assume uma ação, a Integração sobe. Com 10, ele toma o corpo de forma permanente.
- O módulo funciona como base para campanhas no estilo "chip na cabeça".

### 6.15 Ameaças (bestiário)
- **Níveis:** Capanga, Tenente, Elite, Chefão. Os blocos são curtos: pools prontos, ferimentos, blindagem, armas, implantes e táticas.
- **Facções com blocos próprios:** Maelstrom, Tyger Claws, Valentinos, 6th Street, Animals, Voodoo Boys, Scavengers, Wraiths, Aldecaldos, BARGHEST, NCPD, MaxTac, Arasaka, Militech, Kang Tao, ciberpsicopatas e drones/mechs.
- **Personagens canônicos** aparecem só como cartões de referência narrativa, sem estatísticas.

---

## 7. O livro

O livro é escrito em Markdown, empacotado no `.jar` e renderizado na aba **Livro** da mesa, com índice, busca e links internos. A marcação `[[rolar 6d6 dif 2]]` vira um botão que rola na mesa.

- **Capítulos:**
  0. Aviso fan-made e créditos
  1. Bem-vindo a Night City: o que é o jogo, tom e segurança na mesa
  2. A Linha do Tempo: de 1916 a 2077 e depois, com spoilers marcados
  3. O Mundo: NUSA, Free States, a Lua, a economia
  4. Night City: governo, os seis distritos com subdistritos, fixers, ganchos e perigos, e mais Dogtown e Badlands
  5. Corporações
  6. Gangues e Nômades
  7. Tecnologia: ciberware, a Net, o DataKrash, o Blackwall, Soulkiller, engramas e braindance
  8. Criação de Personagem
  9. Regras Básicas
  10. Combate
  11. Ciberpsique
  12. Netrunning
  13. Equipamento e Ciberware (catálogos)
  14. Guia do Mestre: gigs, Calor, Blackwall, eras de campanha
  15. Ameaças (bestiário)
  16. Módulo Engrama
  17. Glossário
- **Era padrão da campanha:** 2077, logo depois dos eventos do jogo. A lenda do V é boato de bar e os finais ficam em aberto. Eras opcionais: 2075–76 (Edgerunners) e pós-2077 (Edgerunners 2).
- **Volume da v1:** de 20 a 30 mil palavras, priorizando o que é usado em jogo.

## 8. A mesa (VTT)

### 8.1 Telas
- **Início:**
  - Criar uma mesa: nome, senha do mestre, e o servidor gera um **código da mesa**.
  - Ou entrar numa mesa: código, nome do jogador e, se for o caso, a senha do mestre.
  - O aviso fan-made aparece aqui.
- **Mesa:**
  - Coluna da esquerda: iniciativa.
  - Centro: mapa em canvas.
  - Direita: abas Ficha, Chat/Rolagens, Livro e, só para o mestre, Mestre.
- O livro também abre em tela cheia.

### 8.2 Fichas automáticas
- O jogador edita **só a própria ficha**, e o mestre edita todas.
- Tudo que é derivado (§6.6) é **calculado no servidor em Java**, que é a única fonte das regras, e enviado a todos.
- **Assistente de criação:** origem → arquétipo (opcional) → atributos → perícias → âncoras → talento → equipamento, com validação dos pontos.
- **Clique para rolar** em perícias, armas, quickhacks e testes de morrendo. A rolagem já aplica penalidades e dados de cromo, e o resultado aparece no chat com os dados coloridos.
- **Abas da ficha:** Principal, Ciberware (diagrama do corpo com espaços), Equipamento, Netrunning, Âncoras e Notas.

### 8.3 Dados e chat
- As rolagens são feitas **no servidor** com `SecureRandom`, e todos veem o mesmo resultado.
- Comando de chat: `/r 7d6 dif 2 cromo 2`.
- **Rolagem secreta** do mestre.

### 8.4 Mapa e editor
- **Grade:** padrão de 40×30 casas, ajustável.
- **Ferramentas do mestre:**
  - parede (bloqueia),
  - meia cobertura,
  - cobertura total,
  - porta (aberta/fechada),
  - terreno perigoso,
  - piso (cores/texturas simples),
  - borracha,
  - texto/rótulo.
- **Desfazer:** o editor desfaz as últimas 20 alterações.
- **Mapas** são salvos na campanha, e há mapas de exemplo genéricos (beco, bar, laboratório). Não são cópias de locais do jogo.
- **Tokens:**
  - Personagens ligados à ficha (ferimentos aparecem no token).
  - NPCs vindos do bestiário.
  - O jogador move o próprio token, e o mestre move todos.
- **Régua** de distância, que mostra a faixa de alcance (curta, média, longa).
- **Névoa de guerra:** o mestre pinta para revelar ou esconder áreas.
- **Visual da cobertura:** o mapa mostra a cobertura e a mesa sugere o modificador ao atacar.

### 8.5 Ferramentas do mestre
- **Iniciativa:** montada pela ordem de Reflexos, com rodada atual e contador de turnos (morrendo e Trauma Team).
- **Bestiário:** adicionar NPCs ao mapa com um clique, cada um com ficha simplificada própria.
- **Shards:** o mestre escreve documentos e os entrega a jogadores específicos, que recebem uma notificação e guardam tudo num arquivo de shards.
- **Gerador de gigs:** tabelas de fixer por distrito, cliente, alvo, local, complicação e pagamento.
- **Braindance:** cadastro de cenas e revelação de pistas (§6.11).
- **Relógios:** Rastro, alarme e qualquer relógio narrativo, visíveis ou ocultos.
- **Calor e Street Cred** do grupo.

### 8.6 Arquitetura técnica
- **Servidor** (`com.sun.net.httpserver`):
  - Arquivos estáticos em `/`.
  - API em `/api/...`.
  - Eventos em tempo real por **SSE** (`GET /api/mesas/{codigo}/eventos`).
  - Ações por `POST /api/mesas/{codigo}/acao` (comandos em JSON).
  - O SSE foi escolhido em vez de WebSocket porque é mais simples sem bibliotecas e passa bem por túneis.
- **O servidor é autoritativo:** guarda o estado da mesa (fichas, mapas, tokens, chat, iniciativa, névoa, shards, relógios), valida as permissões, aplica a ação e transmite o evento resultante a todos.
- **Persistência:** `dados/mesas/{codigo}.json`, gravado com atraso curto depois de cada mudança e carregado ao iniciar.
- **Identidade:** cada pessoa recebe um token aleatório, guardado no `localStorage` do navegador, e o mestre é quem souber a senha da mesa. Não é segurança forte. O guia recomenda **Tailscale**, que forma uma rede privada só com os amigos.
- **Módulos Java:**
  - `regras` (rolagem, ficha, derivados, combate, ciberware, net, catálogos),
  - `mesa` (estado e ações),
  - `servidor` (HTTP/SSE),
  - `json` (leitor e escritor próprios),
  - `persistencia`.
- **Catálogos** (armas, armaduras, ciberware, quickhacks, talentos, origens, arquétipos, bestiário, tabelas de gig) ficam em **arquivos JSON** dentro dos recursos. Assim dá para editar o conteúdo sem mexer em código.
- **Testes:** executor de testes próprio (`TestesMain`) cobrindo regras, JSON e ações da mesa, rodado pelo `build.ps1`. A interface é verificada no navegador.
- **Entrega:**
  - `cromo-e-alma.jar`,
  - `iniciar.bat` (clique duplo, abre na porta 7077),
  - `COMO-JOGAR.md` (instalar o Tailscale, passar o link aos amigos),
  - pasta `dados/`.

## 9. Fases de construção

1. Regras em Java e testes: rolagem, ficha, derivados, combate, ciberpsique, net e catálogos.
2. Servidor: mesas, SSE, ações, persistência, chat e dados.
3. Cliente: telas de início e mesa, ficha automática e assistente de criação.
4. Mapa: editor, tokens, névoa, régua e iniciativa.
5. Ferramentas do mestre: bestiário, shards, gigs, braindance e relógios.
6. Livro: conteúdo dos capítulos e botões de rolagem.
7. Acabamento: visual, mapas de exemplo, `COMO-JOGAR.md` e teste completo com dois navegadores.

## 10. O que fica para quem constrói

- Números exatos de cada item dos catálogos (dano, preço, capacidade), dentro das faixas e do espírito letal acima.
- O texto final dos capítulos, desde que siga o dossiê e não copie fontes.
- Detalhes visuais (fontes livres, ícones próprios em SVG) dentro da direção: escuro, neon ciano e magenta, sem imitar a interface do jogo.
- Pequenas regras de interface (atalhos, ordem das abas).

## 11. Decisões tomadas por mim (para revisar)

- Nome provisório **Cromo & Alma**.
- Sem dependências externas: SSE em vez de WebSocket e testes sem JUnit, para não precisar baixar nada.
- Regras calculadas só no servidor, numa fonte única.
- Era padrão 2077, logo depois do jogo, com os finais em aberto.
- Personagens canônicos sem estatísticas.
- Porta 7077, Tailscale como forma recomendada de hospedar.
- Projeto em `D:\Roberto\Downloads\wargame\cromo-e-alma\` (a pasta desta sessão).
