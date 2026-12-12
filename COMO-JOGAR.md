# Como jogar Cromo & Alma com os amigos

Este guia é para quem nunca hospedou nada. Você (o mestre) roda o servidor no seu PC; os amigos só abrem um link no navegador. **Eles não instalam nada.**

---

## 1. Ter o arquivo `cromo-e-alma.jar`

Você precisa do **Java 21 ou mais novo** instalado. Para conferir, abra o PowerShell e digite:

```powershell
java -version
```

Se aparecer um número de versão 21 ou maior, está pronto. Se der erro, instale o Java (Temurin ou Oracle JDK) e abra o PowerShell de novo.

Agora, uma das duas:

- **Já tem o `cromo-e-alma.jar` na pasta?** Pule para o passo 2.
- **Quer compilar a partir do código?** Na pasta do projeto, rode:

```powershell
powershell -ExecutionPolicy Bypass -File build.ps1
```

O script compila, roda todos os testes, gera os capítulos do livro e cria o `cromo-e-alma.jar`. Se aparecer `FALHOU`, alguma coisa quebrou: leia a mensagem logo acima.

> **Importante:** desligue o servidor (feche a janela do `iniciar.bat`) antes de compilar de novo. Com o servidor ligado, o Windows trava o arquivo `.jar` e o build não consegue substituí-lo.

## 2. Ligar o servidor

Clique duas vezes em **`iniciar.bat`**. Abre uma janela preta escrita mais ou menos assim:

```
Cromo & Alma no ar: http://localhost:7077
  Na mesma rede (Wi-Fi/cabo): http://192.168.0.10:7077
```

Deixe essa janela aberta enquanto jogam. Fechar a janela desliga a mesa (nada se perde: tudo fica salvo).

Abra o navegador em `http://localhost:7077`, preencha **Criar uma mesa** com o nome da mesa, o seu nome e uma **senha de mestre**. Guarde a senha: é com ela que você volta como mestre de outro computador. A mesa ganha um **código de 6 letras**.

Se o Windows perguntar se o Java pode usar a rede, permita em **redes privadas**.

## 3. Deixar os amigos entrarem de casa: Tailscale

Se todos estão na mesma casa (mesmo Wi-Fi), use o endereço "Na mesma rede" que a janela mostra e pule para o passo 4.

Para amigos em outras casas, o jeito mais simples e seguro é o **Tailscale**: ele cria uma rede particular entre vocês, sem mexer no roteador.

1. Entre em `tailscale.com`, crie uma conta grátis e instale o Tailscale no **seu** PC.
2. Cada amigo também instala o Tailscale e entra com a conta dele. (Esse é o único programa que eles instalam, e só se não estiverem na sua casa.)
3. No painel do Tailscale (admin console), use **Share** ou **Invite** para convidar cada amigo para a sua máquina.
4. No seu PC, clique no ícone do Tailscale perto do relógio: o endereço que começa com **100.** é o seu (exemplo: `100.101.102.103`).

## 4. Passar o link e o código

Mande para os amigos:

- o link: `http://100.101.102.103:7077` (troque pelo seu endereço do Tailscale);
- o **código da mesa**.

Na tela inicial, eles preenchem **Entrar numa mesa** com o código e o nome deles, sem senha. O botão **Copiar o link da mesa** no topo já copia o link com o código.

> Cada amigo deve entrar **sempre pelo mesmo navegador**: é ele que lembra quem é quem. Se alguém trocar de computador ou limpar o navegador, entra como um jogador novo; o mestre pode passar a ficha antiga para ele (veja "Problemas comuns").

## 5. Alternativa sem Tailscale: playit.gg

Se os amigos não quiserem instalar nada mesmo:

1. Entre em `playit.gg`, crie uma conta e baixe o programa para Windows.
2. Rode o playit e crie um túnel do tipo **TCP** apontando para a porta local **7077**.
3. O playit mostra um endereço público, parecido com `algumacoisa.joinmc.link:12345`. Mande `http://algumacoisa.joinmc.link:12345` para os amigos.

Atenção: com o playit, a mesa fica acessível para **qualquer pessoa que souber o endereço**. Use uma senha de mestre forte, não divulgue o link e desligue o túnel quando não estiverem jogando.

## 6. Onde ficam os dados e como fazer backup

Tudo fica na pasta **`dados\mesas`**, ao lado do `cromo-e-alma.jar`: um arquivo por mesa, com fichas, mapas, chat, relógios e shards. O servidor salva sozinho a cada mudança.

Para fazer backup:

1. Feche a janela do servidor.
2. Copie a pasta `dados` inteira para um pendrive, um serviço de nuvem ou outra pasta.

Para restaurar, ponha a pasta `dados` de volta ao lado do `.jar` e ligue o servidor.

Para usar outra porta ou outra pasta de dados:

```powershell
java -jar cromo-e-alma.jar --porta 8080 --dados D:\MinhasMesas
```

## Problemas comuns

| Problema | O que fazer |
|---|---|
| A janela preta abre e fecha | O Java não está instalado ou é antigo. Veja o passo 1. |
| `Address already in use` | Já tem um servidor ligado (talvez em outra janela). Feche-o ou use `--porta 8080`. |
| Os amigos não conseguem abrir o link | Confira se o Tailscale está ligado nos dois lados e se o Windows permitiu o Java na rede. |
| O build diz que não consegue escrever o `.jar` | O servidor está ligado. Feche a janela do servidor e rode o build de novo. |
| Um amigo entrou de outro computador e perdeu a ficha | Na ficha antiga, o mestre usa **Passar para** e escolhe o jogador novo. |
| Esqueci a senha de mestre | Não há como recuperar. Crie uma mesa nova; as fichas podem ser recriadas pelo assistente. |
