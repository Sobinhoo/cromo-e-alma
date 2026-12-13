# Como jogar Cromo & Alma com os amigos

Este guia é para quem nunca hospedou nada. Os amigos só abrem um link no navegador: **eles não instalam nada**.

Há dois jeitos de ligar a mesa:

- **Pela internet, de graça (recomendado):** a mesa fica num servidor na nuvem, com um link fixo. Ninguém precisa de VPN nem deixar o PC ligado. Você configura uma vez só, em uns 20 minutos.
- **No seu PC:** bom para jogar na mesma casa ou para testar. Veja a seção 3.

---

## 1. Jogar pela internet (Render + Supabase, grátis)

São dois serviços grátis:

- o **Render** roda o programa da mesa;
- o **Supabase** guarda as mesas, as fichas e os mapas, para nada se perder quando o Render reinicia.

Você precisa de uma conta no **GitHub** com este projeto num repositório seu.

### 1.1. Criar o banco no Supabase

1. Entre em `supabase.com` e crie uma conta (dá para entrar com o GitHub).
2. Clique em **New project**. Escolha um nome (por exemplo `cromo-e-alma`), crie uma senha de banco qualquer (guarde num lugar seguro; o jogo não usa essa senha) e escolha a região **South America (São Paulo)**.
3. Espere o projeto ficar pronto (1 ou 2 minutos).
4. Crie a tabela das mesas. Há dois jeitos:
   - **Você mesmo:** no menu da esquerda, abra **SQL Editor**, clique em **New query**, cole todo o conteúdo do arquivo `supabase/migrations/20261212000000_mesas.sql` deste projeto e clique em **Run**. Deve aparecer `Success. No rows returned`.
   - **Pelo Claude:** diga qual é o projeto e autorize no chat; ele aplica a mesma migração pelo conector do Supabase.
5. Pegue os dois dados que o Render vai usar. Em **Project Settings → API** (ou **API Keys**):
   - a **Project URL**, parecida com `https://abcdefghij.supabase.co`;
   - a **chave secreta**: a `service_role` (aba *Legacy API keys*) ou uma **secret key** que começa com `sb_secret_`.

> **A chave secreta é como a senha do banco.** Ela só vai para o painel do Render. Nunca cole no chat, no grupo dos amigos, num print ou no código. Se vazar, gere outra no Supabase e troque no Render.

### 1.2. Pôr a mesa no ar no Render

1. Entre em `render.com` e crie uma conta **com o GitHub** (assim o Render enxerga os seus repositórios).
2. Clique em **New → Blueprint** e escolha o repositório do Cromo & Alma. O Render lê o arquivo `render.yaml` e já sabe o que montar: um serviço web grátis chamado `cromo-e-alma`.
3. Ele pede duas variáveis. Cole:
   - `SUPABASE_URL`: a Project URL do passo 1.1;
   - `SUPABASE_SERVICE_KEY`: a chave secreta do passo 1.1.
4. Clique em **Apply**. O primeiro deploy leva de 5 a 10 minutos (ele compila o jogo e roda os testes).
5. Quando aparecer **Live**, o link fica no topo da página, parecido com `https://cromo-e-alma.onrender.com`. Esse é o endereço da mesa. Ele não muda.

Para conferir se está tudo certo, abra `https://SEU-LINK.onrender.com/api/ping`. Deve aparecer `{"ok":true,"carregado":true}`.

### 1.3. O que esperar do plano grátis

| O que acontece | Por quê | O que fazer |
|---|---|---|
| O primeiro acesso demora uns 50 segundos | O Render desliga o servidor depois de 15 minutos sem ninguém na mesa | Abra o link uns minutos antes da sessão. Durante o jogo, a mesa manda um sinal a cada 5 minutos e não dorme. |
| A mesa mostra "O arquivo de mesas está fora do ar" | O Supabase pausa o projeto depois de 7 dias sem uso | Entre no painel do Supabase, abra o projeto e clique em **Restore project**. Em alguns minutos a mesa volta sozinha. |

Nada se perde quando o Render dorme ou reinicia: as mesas estão no Supabase.

---

## 2. Mesa rápida e convite

1. Abra o link da mesa.
2. Em **Mesa rápida**, escreva só o seu nome e clique em **Criar mesa**. Você vira o mestre.
3. Aparece a sua **senha de mestre**, quatro palavras como `cupim-bolso-floresta-barco`. **Copie e guarde.** É com ela que você volta como mestre de outro computador. Não tem como recuperar.
   - Prefere escolher o nome da mesa ou a sua própria senha? Abra **Mais opções** antes de criar.
4. Clique em **Copiar convite** e cole no grupo dos amigos. O convite já traz o link com o código da mesa.
5. Cada amigo abre o convite, escreve o nome e clica em **Entrar**. Pronto.

Dentro da mesa, o botão **Convidar** (no topo, só para o mestre) copia o convite de novo.

Cada personagem pode ter um **retrato**: na aba Ficha, clique no círculo ao lado do nome e escolha na galeria. Sem escolha, a ficha usa o retrato do arquétipo. Os inimigos ganham o retrato da facção deles, com traços amarelos no canto indicando Tenente, Elite ou Chefão.

> Cada amigo deve entrar **sempre pelo mesmo navegador**: é ele que lembra quem é quem. Se alguém trocar de aparelho ou limpar o navegador, entra como um jogador novo; na ficha antiga, o mestre usa **Passar para** e escolhe o jogador novo.

No celular, a mesa mostra uma coluna por vez. Use a barra **Ficha e chat / Mapa / Iniciativa** logo abaixo do topo.

---

## 3. Jogar no seu PC

Bom para jogar com todo mundo na mesma casa, ou para testar sem internet.

### 3.1. Ter o Java e o `cromo-e-alma.jar`

Você precisa do **Java 21 ou mais novo**. Para conferir, abra o PowerShell e digite:

```powershell
java -version
```

Se aparecer 21 ou maior, está pronto. Se der erro, instale o Java (Temurin ou Oracle JDK) e abra o PowerShell de novo.

- **Já tem o `cromo-e-alma.jar` na pasta?** Siga para 3.2.
- **Quer compilar a partir do código?** Na pasta do projeto, rode:

```powershell
powershell -ExecutionPolicy Bypass -File build.ps1
```

O script compila, roda os testes, gera os capítulos do livro e cria o `cromo-e-alma.jar`. Se aparecer `FALHOU`, leia a mensagem logo acima.

> Desligue o servidor (feche a janela do `iniciar.bat`) antes de compilar de novo. Com o servidor ligado, o Windows trava o `.jar` e o build não consegue substituí-lo.

### 3.2. Ligar

Clique duas vezes em **`iniciar.bat`**. Abre uma janela preta parecida com esta:

```
Mesas guardadas em: arquivos em D:\...\dados\mesas
Cromo & Alma no ar: http://localhost:7077
  Na mesma rede (Wi-Fi/cabo): http://192.168.0.10:7077
```

Deixe a janela aberta enquanto jogam. Fechar desliga a mesa, mas nada se perde: tudo fica salvo na pasta `dados\mesas`.

Abra `http://localhost:7077` e siga a seção 2. Os amigos na mesma casa usam o endereço "Na mesma rede". Se o Windows perguntar se o Java pode usar a rede, permita em **redes privadas**.

### 3.3. Backup

Feche a janela do servidor e copie a pasta `dados` inteira para um pendrive ou para a nuvem. Para restaurar, ponha a pasta de volta ao lado do `.jar`.

Para usar outra porta ou outra pasta:

```powershell
java -jar cromo-e-alma.jar --porta 8080 --dados D:\MinhasMesas
```

---

## 4. Apêndice: amigos de fora rodando no seu PC

Só faz sentido se você não quiser usar a nuvem da seção 1.

- **Tailscale** (`tailscale.com`): cria uma rede particular entre vocês. Você e cada amigo instalam e entram com a conta; no painel, use **Share** para convidar cada um. O seu endereço começa com `100.`, e o link fica `http://100.x.y.z:7077`.
- **playit.gg**: crie um túnel **TCP** para a porta local **7077** e mande o endereço público que ele mostrar. Atenção: qualquer pessoa que souber o endereço chega à mesa. O servidor limita as tentativas de senha, mas use uma senha forte e desligue o túnel quando não estiverem jogando.

---

## Problemas comuns

| Problema | O que fazer |
|---|---|
| "O arquivo de mesas está fora do ar" (erro 503) | O Supabase pausou ou a chave está errada. Entre no painel do Supabase e clique em **Restore project**. Se não estiver pausado, confira `SUPABASE_URL` e `SUPABASE_SERVICE_KEY` no Render (**Environment**). |
| "Muitas tentativas. Espere um minuto." (erro 429) | Alguém errou a senha de mestre 5 vezes seguidas. Espere um minuto e tente de novo com a senha certa. |
| "Muitas mesas criadas daqui. Espere uma hora." | O mesmo endereço criou 10 mesas na última hora. Use uma das mesas que já criou. |
| O link demora muito para abrir | É o Render acordando (até 1 minuto). Se passar de 2 minutos, veja no painel do Render se o deploy está **Live**. |
| O link não abre de jeito nenhum | Confira o endereço (termina em `.onrender.com`) e abra `/api/ping`. No PC: o `iniciar.bat` precisa estar aberto. |
| Um amigo entrou de outro aparelho e perdeu a ficha | Na ficha antiga, o mestre usa **Passar para** e escolhe o jogador novo. |
| Esqueci a senha de mestre | Não há como recuperar. Crie uma mesa nova; as fichas podem ser refeitas pelo assistente. |
| `Address already in use` (no PC) | Já tem um servidor ligado. Feche-o ou use `--porta 8080`. |
| O build diz que não consegue escrever o `.jar` | O servidor está ligado. Feche a janela dele e rode o build de novo. |
