# Cromo & Alma

**Um RPG de mesa fan-made, não oficial e sem fins comerciais, inspirado no universo de Cyberpunk 2077.**

Cyberpunk, Cyberpunk 2077, Cyberpunk RED e Night City são marcas de CD PROJEKT S.A. e R. Talsorian Games. Este projeto não é afiliado nem endossado por eles. Não usa arte, logos nem interface oficiais. Todas as regras são originais: nada foi copiado do Cyberpunk RED.

## O que é

Um livro de regras e uma mesa virtual no mesmo programa:

- **O livro** (aba Livro): 18 capítulos sobre o mundo, as regras, o guia do mestre, o bestiário e um módulo opcional. Os botões 🎲 no texto rolam direto na mesa.
- **As fichas** (aba Ficha): assistente de criação, cálculos automáticos (ferimentos, Ruído, capacidade de ciberware, RAM, pools), ciberware com espaços por parte do corpo, quickhacks, Âncoras e reputação.
- **A mesa**: mapa em grade com névoa de guerra, portas, cobertura e régua; iniciativa; chat com rolagens; relógios; ferramentas do mestre (bestiário, gigs, shards, braindance, Calor, Trauma Team).

O sistema usa o **Pool de Rua**: Atributo + Perícia em d6, cada 5 ou 6 é um acerto. O combate é letal e o cromo cobra seu preço na trilha de **Ruído**.

## Como jogar

Veja **[COMO-JOGAR.md](COMO-JOGAR.md)**: passo a passo para ligar o servidor e chamar os amigos (eles só precisam de um navegador).

## Como compilar

Requer o **JDK 21 ou mais novo**. Não há nenhuma outra dependência.

```powershell
powershell -ExecutionPolicy Bypass -File build.ps1
```

| Opção | O que faz |
|---|---|
| (nenhuma) | Compila, gera o livro, roda os testes e cria `cromo-e-alma.jar`. |
| `-SemTestes` | Compila e empacota sem rodar os testes. |
| `-SoTestes` | Compila e roda os testes (Java e, se houver Node.js, os testes de JavaScript). |

Desligue o servidor antes de compilar: com ele ligado, o Windows trava o `.jar`.

Para rodar: `java -jar cromo-e-alma.jar [--porta 7077] [--dados dados]`, ou clique duas vezes em `iniciar.bat`.

## Estrutura

```
src/main/java/cromo/
  json/       leitor e escritor de JSON próprio
  regras/     dados, rolagem, ficha, ciberware, catálogo, gerador do livro
  mesa/       estado da mesa, ações, mapa, visão filtrada por jogador, ferramentas do mestre
  servidor/   servidor HTTP (eventos em tempo real por SSE), persistência
src/main/resources/
  catalogos/  armas, armaduras, implantes, quickhacks, talentos, ameaças, origens, arquétipos, gigs, mapas
  livro/      capítulos em Markdown (13 e 15 são gerados dos catálogos no build)
  web/        cliente em HTML, CSS e JavaScript puro
src/test/     testes Java (executor próprio) e testes JavaScript (Node)
docs/specs/   o documento de design
```

O servidor é a autoridade: toda regra é aplicada em Java, e cada jogador recebe só o que pode ver (o mestre vê tudo; a névoa, os NPCs escondidos, os shards dos outros e as pistas não achadas ficam fora do que o jogador recebe).
