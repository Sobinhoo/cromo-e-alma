# Como jogar Cromo & Alma com os amigos

A mesa roda no PC do mestre. Os amigos entram pelo **Radmin VPN**, que é grátis e liga os PCs como se estivessem na mesma casa. Depois disso, eles só abrem um link no navegador.

---

## 1. Uma vez só: montar a rede no Radmin VPN

**Mestre:**

1. Baixe e instale o Radmin VPN em `radmin-vpn.com`.
2. Abra o programa e clique em **Rede → Criar rede** (em inglês, *Create Network*). Dê um nome (por exemplo `cromo-e-alma`) e uma senha.
3. Mande o nome e a senha da rede para os amigos.

**Cada amigo:**

1. Instala o Radmin VPN.
2. Clica em **Rede → Entrar na rede** (em inglês, *Join Network*) e digita o nome e a senha que o mestre mandou.

Pronto: todos aparecem na lista do Radmin. Cada PC ganha um endereço que começa com `26.`.

---

## 2. Em cada sessão

**Mestre:**

1. Deixe o Radmin VPN aberto e ligado (o botão de energia dele fica verde).
2. Clique duas vezes em **`iniciar.bat`**. Abre uma janela preta parecida com esta:

   ```
   Abra no navegador: http://localhost:7077
     Na mesma casa (Wi-Fi/cabo): http://192.168.0.3:7077
     Radmin VPN (mande este aos amigos): http://26.184.235.192:7077
   O convite da mesa já sai com o endereço para os amigos.
   ```

   Deixe essa janela aberta enquanto jogarem. Fechar desliga a mesa, mas nada se perde: tudo fica salvo na pasta `dados`.
3. Abra `http://localhost:7077` no navegador.
4. Em **Mesa rápida**, escreva o seu nome e clique em **Criar mesa**. Você vira o mestre.
5. Aparece a sua **senha de mestre**, quatro palavras como `cupim-bolso-floresta-barco`. **Copie e guarde**: é com ela que você volta como mestre. Não tem como recuperar.
6. Clique em **Copiar convite** e cole no grupo. O convite já vem com o endereço `26.` do Radmin, mesmo que você tenha aberto pelo `localhost`.

**Amigos:** com o Radmin ligado, abrem o convite, escrevem o nome e clicam em **Entrar**.

Na próxima sessão, a mesa já existe. Basta ligar o Radmin e o `iniciar.bat`, e o mesmo convite continua valendo. Dentro da mesa, o botão **Convidar** (no topo, só para o mestre) copia o convite de novo.

> Cada amigo deve entrar **sempre pelo mesmo navegador**: é ele que lembra quem é quem. Se alguém trocar de aparelho ou limpar o navegador, entra como jogador novo; na ficha antiga, o mestre usa **Passar para** e escolhe o jogador novo.

### Retratos e celular

- Cada personagem pode ter um **retrato**: na aba Ficha, clique no círculo ao lado do nome e escolha na galeria. Sem escolha, a ficha usa o retrato do arquétipo. Os inimigos ganham o retrato da facção deles, com traços amarelos no canto indicando Tenente, Elite ou Chefão.
- No celular ou em telas estreitas, a mesa mostra uma coluna por vez. Use a barra **Ficha e chat / Mapa / Iniciativa** logo abaixo do topo.

---

## 3. Para quem compila o jogo

Você precisa do **Java 21 ou mais novo**. Para conferir, abra o PowerShell e digite:

```powershell
java -version
```

Para compilar, rodar os testes e gerar o `cromo-e-alma.jar`, rode na pasta do projeto:

```powershell
powershell -ExecutionPolicy Bypass -File build.ps1
```

> Feche a janela do `iniciar.bat` antes de compilar. Com o servidor ligado, o Windows trava o `.jar`.

**Backup:** feche o servidor e copie a pasta `dados` para um pendrive ou para a nuvem. Para restaurar, ponha a pasta de volta ao lado do `.jar`.

**Outra porta ou outra pasta:**

```powershell
java -jar cromo-e-alma.jar --porta 8080 --dados D:\MinhasMesas
```

---

## 4. Apêndice: outros jeitos

- **Tailscale** (`tailscale.com`): também funciona. O servidor mostra o endereço `100.` e o convite usa ele quando não acha o Radmin.
- **Nuvem (Render + Supabase):** o projeto tem `Dockerfile` e `render.yaml` prontos. O Render pede um cartão para verificação mesmo no plano grátis. Com as variáveis `SUPABASE_URL` e `SUPABASE_SERVICE_KEY`, as mesas ficam no Supabase; a tabela está em `supabase/migrations/`.

---

## Problemas comuns

| Problema | O que fazer |
|---|---|
| O amigo não consegue abrir o link | Confira se os dois estão com o Radmin ligado e na mesma rede, e se o `iniciar.bat` está aberto. No Radmin, clique com o botão direito no nome do mestre → **Ping**: se não responder, o problema é o Radmin. |
| Abre no PC do mestre, mas não no dos amigos | O Windows bloqueou o Java. Abra **Firewall do Windows → Permitir um aplicativo**, ache **Java(TM) Platform SE binary** e marque **Pública** e **Privada**. |
| A janela preta diz "Não achei o Radmin VPN ligado" | Ligue o Radmin VPN, feche a janela do `iniciar.bat` e abra de novo. |
| O convite veio com `localhost` | A mesa foi ligada antes do Radmin. Feche o `iniciar.bat`, ligue o Radmin e abra o `iniciar.bat` de novo. |
| "Muitas tentativas. Espere um minuto." | Alguém errou a senha de mestre 5 vezes seguidas. Espere um minuto. |
| Um amigo entrou de outro aparelho e perdeu a ficha | Na ficha antiga, o mestre usa **Passar para** e escolhe o jogador novo. |
| Esqueci a senha de mestre | Não há como recuperar. Crie uma mesa nova. |
| `Address already in use` | Já tem uma mesa ligada. Feche a outra janela ou use `--porta 8080`. |
