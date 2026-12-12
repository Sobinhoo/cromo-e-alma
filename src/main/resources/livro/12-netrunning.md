# Netrunning

Desde o DataKrash não existe uma Net aberta. Cada prédio, cada veículo, cada implante vive numa rede local, e para invadi-la o **netrunner** precisa estar perto, ligado por um **cyberdeck** instalado no Sistema Operacional. Netrunning neste jogo é uma corrida contra o tempo: a **Corrida de Rastro**.

## RAM

A **RAM máxima** é o valor do cyberdeck + ⌊Intelecto ÷ 2⌋. Ela é a energia mental do runner: cada quickhack gasta RAM, e ela **recupera 2 por turno** (a mesa recupera sozinha no começo da vez do personagem).

## O deck

Cada cyberdeck tem **espaços de quickhack** (o de rua tem 2, o básico tem 3 e o militar, 6). O runner escolhe quais quickhacks ficam **carregados** no deck, e só esses podem ser lançados. Trocar o que está carregado leva alguns minutos com o deck aberto: dá para fazer entre cenas, nunca no meio de um combate. Na mesa, marque "No deck" na aba Netrunning. Se nada for escolhido, o deck vem com os mais baratos.

## Quickhack

Lançar um quickhack é **uma ação**. O runner rola **Intelecto + Netrunning** contra o **ICE do alvo**, uma dificuldade de 1 a 4, e gasta a RAM do hack.

| ICE | Exemplo |
|---|---|
| 1 | Câmera de rua, porta de megabloco, implante barato. |
| 2 | Segurança de loja, drone de patrulha, capanga com cromo bom. |
| 3 | Rede de corporação média, tenente de gangue, torreta militar. |
| 4 | Andar alto da Arasaka, netrunner de elite, sistema militar. |

Exemplo: Kai tem Intelecto 4 e Netrunning 3. Ele usa Laço de Câmera numa rede de ICE 2: [[rolar 7d6 dif 2]].

Os quickhacks se dividem em quatro categorias:

- **Furtivo:** Ping, Laço de Câmera, Distração.
- **Controle:** Cegar, Travar Arma, Interferir Comunicação.
- **Combate:** Curto-Circuito, Superaquecer, Contágio.
- **Supremo:** Apagão Sináptico, Surto Induzido, Detonação.

Custos e efeitos de cada um estão em [Equipamento e Ciberware](#13-equipamento/quickhacks).

## O Rastro

Toda rede ou alvo importante tem um **relógio de Rastro de 6 segmentos**. Cada quickhack **avança o relógio de 1 a 3** segmentos (o catálogo diz quanto). Quando o relógio **enche, o alvo localiza o runner**:

- o **ICE contra-ataca**, com dano neural ou Ruído, a critério do mestre;
- **todos os hostis sabem onde o runner está**;
- o mestre pode acionar a **NetWatch**.

Na mesa, o mestre cria o relógio no painel (por exemplo, "Rastro da Arasaka", 6 segmentos) e o netrunner escolhe esse relógio na aba Netrunning antes de hackear. O relógio avança sozinho e a mesa avisa quando ele enche.

## Brecha

Antes de hackear uma rede pesada, o runner pode abrir uma **Brecha**: uma ação de **Intelecto + Netrunning**. **Cada acerto reduz em 1 o custo de RAM** dos próximos hacks naquela rede até o fim da cena, mas a Brecha **também avança o Rastro em 1**.

Exemplo: [[rolar 7d6 dif 1]]. Com 3 acertos, os próximos hacks custam 3 de RAM a menos (nunca menos que 1).

## O Blackwall

O Blackwall não tem número. É uma **regra narrativa**: chegar perto dele gera **Ruído alto** e consequências escolhidas pelo mestre, usando a tabela do [Guia do Mestre](#14-guia-do-mestre/o-blackwall). Personagens que mexem com o muro raramente voltam iguais.

:::quadro Exemplo de corrida
Kai precisa abrir a porta de um laboratório (ICE 2) e cegar duas câmeras sem ser localizado. O relógio de Rastro da rede começa vazio.

1. **Brecha:** 2 acertos. Hacks custam 2 a menos. Rastro 1/6.
2. **Laço de Câmera** na primeira câmera: sucesso. Rastro 2/6.
3. **Laço de Câmera** na segunda: sucesso. Rastro 3/6.
4. **Ping** para achar a porta: Rastro 4/6.
5. A porta abre com um hack de Controle que avança 2: Rastro **6/6**. O ICE contra-ataca, Kai ganha 2 de Ruído e todos os guardas sabem onde ele está. A equipe tem um turno para entrar e sumir.
:::

:::quadro Na mesa
- Netrunners funcionam melhor dentro da equipe: enquanto os outros entram, o runner abre portas e cega olhos. O Rastro dá a pressão.
- Diga o tamanho do relógio antes. Parte da graça é o runner decidir se arrisca o último hack.
- Fora de combate, hackear também é investigação: ler e-mails, rastrear uma transferência, achar quem pagou o assassino.
:::
