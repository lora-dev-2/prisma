# Prisma: tela inicial ultra leve para Android TV, no estilo Apple

> Documento de design, 30/11/2026. Nome escolhido pelo usuário.

## 1. Intenção e o porquê

O usuário quer uma tela inicial (launcher) própria para os aparelhos Android TV da casa, que:

- tenha visual **premium no estilo Apple (iOS 26 / tvOS 26, Liquid Glass)**: branco gelo, vidro fosco, tipografia grande e firme, relógio gigante de vidro;
- seja **ultra leve**, mais leve que o Free My TV, porque os aparelhos são fracos (1 GB e 1,4 GB de RAM);
- substitua de vez a tela antiga: **Wi-Fi, Bluetooth, ajustes, todos os apps e entradas HDMI** acessíveis dela, sem precisar voltar à tela do Google;
- funcione em **qualquer Android TV** (TCL, Xiaomi, Sony, Philips, Hisense, e o projetor HY320 que ele vai comprar).

Hoje os dois aparelhos usam o **Free My TV** (github.com/simbasjungles/free-my-tv, MIT) como tela inicial. Ele funciona, mas é genérico, mais pesado do que precisa e tem coisas que o usuário não usa (cotações, recomendações). A Prisma substitui o Free My TV.

### Referências que o usuário enviou (o que levar de cada uma)

| Referência | O que levar |
|---|---|
| Tela de bloqueio "01:18" em azul-noite | Relógio gigante feito de vidro, com o fundo aparecendo pelos números. Elemento principal da tela |
| Pôster "iPhone 17 PRO" e "Apple's Classified Design Secrets" | Tipografia enorme e firme, fundo branco gelo, muito espaço vazio |
| Maçã de vidro fosco com arco-íris | Borda de arco-íris sutil (refração) como detalhe de marca |
| Botões de vidro "Back / maçã / +" | Pílulas e círculos foscos sobre cinza claro, com sombra suave e borda brilhante |
| Pílula "Explore" transparente | Vidro claro com contorno brilhante, para o item em foco |

## 2. Objetivos, não objetivos e anti-objetivos

**Objetivos (v1)**
1. Tela inicial com relógio gigante de vidro, data, clima e uma "dock" de vidro com os apps favoritos.
2. Tela "Todos os apps".
3. "Central de Controle" de vidro com atalhos para Wi-Fi, Bluetooth, som, tela, data e hora, armazenamento, apps, todos os ajustes e (só na TV) entradas HDMI e TV ao vivo.
4. Tema automático: claro de dia, escuro à noite, com opção de travar em claro ou escuro.
5. Papéis de parede próprios no estilo Apple (claro e escuro), gerados por código; opção de usar uma foto do usuário.
6. Ajustes da própria Prisma (cidade, tema, fundo, apps da dock), sem depender do PC.
7. Peso: menor que o Free My TV em todas as medidas (ver §6).

### Duas versões, um código só (pedido do usuário)

| | **Prisma** | **Prisma Max** |
|---|---|---|
| Para quem | A maioria das TVs | TVs e sticks realmente fracos |
| Acesso | Nenhum acesso especial (sem ADB por dentro) | Acesso total pelo ADB da própria TV (`127.0.0.1:5555`), como o Free My TV |
| Otimização | Pelo PC, com script (fase 2) | Pela própria TV, sem PC: desativa o lixo da marca, fecha o que roda à toa, botão "desfazer tudo" |
| Instalação | Simples | Ligar a depuração e aceitar "Permitir depuração" na TV uma vez |

- As duas saem do mesmo código; o script de build gera dois APKs (pacotes diferentes, podem coexistir).
- O otimizador do PC e o da Prisma Max usam **as mesmas listas por marca**: apps que podem ser desativados e apps **protegidos** (ex.: nunca tocar no `com.xiaomi.android.tvsetup.partnercustomizer` da Xiaomi; ver o caso de reset de fábrica nos Xiaomi documentado no Free My TV). Ponto de partida: as listas DEBLOAT/PROTECTED do Free My TV (MIT) mais o que foi aprendido na TV TCL e no Mi Stick.
- Regras de segurança da Prisma Max: nunca desativar nada protegido; "desfazer tudo" sempre visível; mostrar ao usuário a lista exata antes de aplicar; vigia de travamento (3 quedas da tela inicial em 5 min → devolve a tela inicial original sozinha, como o `Watchdog` do Free My TV).

**Ordem de construção (fases)**
1. Prisma (tela inicial, sem acesso especial).
2. Otimizador pelo PC (script com as listas por marca).
3. Prisma Max (mesma tela + otimizador dentro da TV, reaproveitando as listas da fase 2).

**Não objetivos (fora da v1)**
- ADB dentro da Prisma comum (só a Prisma Max usa).
- Recomendações, TMDB, "continuar assistindo", cotações, notícias.
- Vídeos aéreos (o protetor de tela entra na v1: ver §8).
- Atualização automática, publicação na Play Store.
- LG (webOS) e Samsung (Tizen).
- Busca por voz.

**Anti-objetivos (falhou, mesmo funcionando)**
- Ficar mais pesada que o Free My TV, ou travar/engasgar no Mi Stick.
- Deixar o usuário **sem tela inicial** se a Prisma der problema.
- Atrapalhar Netflix, Disney+, YouTube ou Globoplay.
- Parecer um "template" genérico de vidro, sem identidade.
- Usar material protegido da Apple (papéis de parede originais, fonte SF Pro, logo da Apple).

## 3. Restrições

**Aparelhos**

| | TV TCL | Mi TV Stick |
|---|---|---|
| Modelo | UnionTV (TCL), chip Realtek | MiTV-AESP0 "aquaman", Amlogic |
| Android | 9 (API 28) | 9 (API 28) |
| RAM | 1,4 GB | 1 GB |
| Resolução da interface | **1280×720** (o screencap sai em 1280×720) | **1920×1080** |
| IP na rede | IP_DA_TV | IP_DO_STICK |
| Entradas HDMI | Sim (TV ao vivo: com.tcl.tv) | Não |
| Apps na dock | Netflix, YouTube, Disney+, Spotify | Netflix, YouTube, Disney+, Globoplay |
| Estado atual | Free My TV como Início; Projectivy instalado; tvlauncher do Google desativado | Free My TV como Início; tvlauncher do Google desativado |
| Fuso | America/Recife (de propósito: o Android 9 ainda aplica horário de verão em São Paulo) | America/Recife |

- **Android 9 não tem desfoque em tempo real** (RenderEffect é do Android 12). O vidro é simulado (ver §5.3).
- Layout em **dp**, pensado para funcionar igual em 720p e 1080p.
- Tem que funcionar só com o **controle remoto** (D-pad, OK, Voltar, Home, Menu).
- Usuário está no Brasil; interface em **português**.
- **Alcance da v1 (decisão do Claude):** testada só na TV TCL e no Mi Stick, que são Android TV certificados pelo Google. O usuário pretende ligar o Mi Stick no projetor HY320, então o Android do projetor não é alvo de teste. Mesmo assim, para não quebrar em caixas Android "comuns" (AOSP, sem catálogo Leanback e sem o app de ajustes de TV): a lista de apps junta `CATEGORY_LEANBACK_LAUNCHER` **e** `CATEGORY_LAUNCHER` (sem repetir), e todo atalho de ajuste termina em `Settings.ACTION_SETTINGS`. Ajustes extras para Android 11+ (permissões de armazenamento, nome do Wi-Fi) ficam para quando houver um aparelho assim para testar.

**Ferramentas e licenças**
- Java puro, **sem AndroidX e sem Gradle** (mesma abordagem do Free My TV). minSdk 26, targetSdk 34.
- Toolchain no Windows: JDK 17, Android build-tools 34, platform android-34 (~500 MB de download). Script de build em **PowerShell** (inspirado no `build.ps1` do tvOS-Launcher e no `build.sh` do Free My TV, incluindo o conserto das barras invertidas do aapt2 no Windows).
- Reaproveitamento com crédito, num arquivo `NOTICE`: Free My TV (MIT), Glass TV (github.com/cocombee/glass-tv, MIT), Inter (SIL OFL), dados de clima Open-Meteo (CC BY 4.0, exige atribuição visível).
- Nada da Apple: fonte **Inter** no lugar da SF Pro, papéis de parede próprios.

## 4. Formas de construir (abordagens)

| | Caminho | Peso | Por que não |
|---|---|---|---|
| **A (escolhido)** | Do zero, em Java puro, sem bibliotecas. Reaproveita trechos do Free My TV (atalhos de ajustes com alternativas, entradas HDMI, imagens dos apps, clima) e o truque do vidro do Glass TV | APK ~0,3–1 MB; meta < 45 MB de RAM | — |
| B | Partir do Glass TV | ~80–100 MB de RAM | Mais pesado que o próprio Free My TV |
| C | Partir do tvOS-Launcher | APK de 7 MB | Faz muito mais do que precisamos; limpar dá o mesmo trabalho |
| — | FLauncher e outros em Flutter | APK de 10–18 MB | Pesados demais para 1 GB; GPL |

O usuário aprovou A, junto com: só Android, tela inicial primeiro (otimizador depois) e tema automático.

## 5. Como funciona

### 5.1 Tela inicial

```
┌────────────────────────────────────────────────────────────┐
│ fundo: papel de parede Prisma (claro ou escuro)            │
│                                         (⇥)(◉)   ← vidro   │
│  Segunda, 30 de novembro · ☁ 21° Chuva                      │
│                                                             │
│   ██████  ██████   ██████  ██████                           │
│   ██  ██  ██  ██ : ██  ██  ██  ██   ← relógio de vidro      │
│   ██████  ██████   ██████  ██████     borda arco-íris       │
│                                                             │
│   ╭─────────────────────────────────────────────────────╮   │
│   │ [Netflix] [YouTube] [Disney+] [Globoplay]   [ ⋯ ]   │   │ ← dock de vidro
│   ╰─────────────────────────────────────────────────────╯   │
└────────────────────────────────────────────────────────────┘
(⇥) = entradas HDMI (só aparece se houver entradas)   (◉) = Central de Controle
```

- **Relógio**: horas e minutos gigantes, peso fino (Inter Thin/ExtraLight), feitos de vidro: o texto é preenchido com o pedaço desfocado do fundo + branco translúcido + contorno brilhante com arco-íris sutil. Sem segundos (não redesenha toda hora; atualiza 1× por minuto).
- **Linha de info**: data por extenso + clima atual de Open-Meteo (ícone, temperatura, descrição, máxima e mínima). Se não houver internet ou cidade, a parte do clima some.
- **Dock**: painel de vidro com os favoritos (padrão: os 4 apps de cada aparelho, §3) + botão "⋯" para Todos os apps. Máximo de 7 favoritos.
- **Cartões dos apps**: brancos e sólidos (conteúdo não leva vidro), cantos ~22 px na escala de 1080p, com o **ícone do app centralizado** e o nome embaixo, em cinza escuro. Decisão do Claude: usar o ícone (que todo app tem) em vez do "banner" de TV, porque os banners das marcas vêm com fundo escuro e o usuário quer cartões brancos. Se o app não tiver ícone bom, usa o banner reduzido.
- **Foco** (D-pad): o item em foco cresce **1,10×** em ~200 ms com desaceleração, ganha sombra maior e contorno branco brilhante de vidro; um brilho diagonal passa uma vez pelo cartão. Ao apertar OK, encolhe para 0,96 por 100 ms. Sem efeito parallax contínuo.
- **Teclas**: OK abre o app. Voltar na tela inicial não faz nada. Home sempre volta para a tela inicial. **Menu** (ou OK segurado) num app da dock abre opções: mover para esquerda/direita, tirar da dock, informações do app.

### 5.2 Todos os apps e Central de Controle

- **Todos os apps**: grade de cartões brancos (mesmo estilo da dock) sobre o fundo; ordem alfabética. Menu num app: adicionar à dock / tirar da dock / informações. Lista vem de `CATEGORY_LEANBACK_LAUNCHER`; esconde a própria Prisma.
- **Central de Controle**: painel de vidro que entra pela direita, com blocos:
  - **Wi-Fi** (mostra o nome da rede ou "desconectado") → `Settings.ACTION_WIFI_SETTINGS`
  - **Bluetooth / controles e acessórios** → `com.google.android.intent.action.CONNECT_INPUT`, alternativa `MainSettings`
  - **Som** → `ACTION_SOUND_SETTINGS`
  - **Tela** → `ACTION_DISPLAY_SETTINGS` restrito a `com.android.tv.settings`, alternativa `MainSettings`
  - **Data e hora** → `ACTION_DATE_SETTINGS`
  - **Armazenamento** → `ACTION_INTERNAL_STORAGE_SETTINGS`
  - **Apps** → `ACTION_MANAGE_APPLICATIONS_SETTINGS`
  - **Ajustes da Prisma** (§5.5)
  - **Todos os ajustes** → `ACTION_SETTINGS`, alternativa `com.android.tv.settings/.MainSettings`
  - Regra para todos: só mostra o bloco se `resolveActivity` encontrar quem abra; cada abertura protegida contra `ActivityNotFoundException`.
- **Entradas (só na TV)**: lista de vidro com as entradas HDMI de `TvInputManager` (tipo HDMI, sem pai; filho CEC empresta o nome) e "TV ao vivo". Na TCL, só `INPUT_STATE_CONNECTED` conta como conectado (a TCL marca tudo como "standby"). Abre com `TvContract.buildChannelUriForPassthroughInput(id)`. Lógica copiada do Free My TV (`HomeApps.inputs`, `inputIntent`, `liveTv`). Se não houver entradas, o botão some (Mi Stick).

### 5.3 Vidro sem pesar

Truque do Glass TV, adaptado:
1. Ao abrir (ou ao trocar o fundo/tema), o papel de parede é reduzido para 1/8 do tamanho, desfocado (raio ~20 px), com saturação ×1,3 e brilho +5%, e salvo em arquivo. Nunca é refeito a cada quadro.
2. Cada painel de vidro (dock, botões redondos, Central de Controle, relógio) desenha **o seu pedaço** dessa imagem, alinhado com a posição na tela.
3. Por cima: preenchimento branco (claro: 55–65%; escuro: preto 35–45%), linha de brilho de 1 px no topo (70% → 0%), contorno fino de 15% branco, brilho interno suave no topo (18% → 0%).
4. Sombra pré-desenhada (9-patch): preto 20%, desfoque ~24 px, deslocamento 8 px.
5. Cantos: dock ~40 px, painéis ~28–32 px, botões em pílula/círculo (escala 1080p).
- Vidro **só** na camada de controles: dock, botões, Central de Controle, relógio. Fundo e cartões não levam vidro (regra da Apple, `liquid-glass.md`).

### 5.4 Papéis de parede e tema

- Gerados **por código** na primeira vez e salvos em arquivo (custo zero no APK):
  - **Claro**: branco gelo com duas ou três manchas grandes e suaves de cor (lilás, azul, pêssego), no espírito do iOS 26.
  - **Escuro**: ondas suaves em azul-noite, no espírito da referência "01:18".
- Opção de usar uma **foto** em `Pictures/` do aparelho (escolhida nos Ajustes da Prisma).
- **Tema**: Automático (padrão), Claro ou Escuro. Automático usa o nascer e o pôr do sol do Open-Meteo para a cidade escolhida; sem internet, usa 6h–18h.
- **Como fundo e tema se combinam (decisão do Claude):**
  - O "Fundo" nos ajustes é **Prisma** (par claro + escuro gerados) ou **Foto**.
  - Com **Prisma**, o tema troca o papel de parede inteiro: claro de dia, escuro à noite.
  - Com **Foto**, a mesma foto nos dois temas; no escuro a foto recebe uma camada preta de 35% e o vidro fica escuro.
  - As duas versões desfocadas (clara e escura) são geradas juntas e guardadas em arquivo (cada uma tem só 1/8 do tamanho da tela). A troca de tema só escolhe outro arquivo e outra cor de vidro: nada é desfocado de novo na hora.
  - A troca acontece quando a tela inicial abre ou volta a aparecer, e também na virada de minuto do relógio se ela estiver visível. Não há processo em segundo plano.

### 5.5 Ajustes da Prisma

Tela simples, de vidro, só com: **Cidade** (busca no geocoding do Open-Meteo), **Tema**, **Fundo** (claro, escuro, foto), **Apps da dock**, **Sobre** (versão, créditos e atribuição do Open-Meteo).

### 5.6 Virar a tela inicial e não deixar o usuário sem saída

- O app declara `MAIN` + `HOME` + `DEFAULT` (e `ALL_APPS` para o botão de apps do controle).
- A troca é feita **pelo PC, via ADB**, num script `instalar.ps1`, por aparelho.
- **Rede de segurança (decisão do Claude):** sempre fica **outra tela inicial instalada e habilitada**, mas não padrão:
  - **Reserva = Free My TV, mantido instalado.** O script primeiro põe o Free My TV em modo "Original" (pela própria tela dele, guiada pelo PC). Ele então reativa o que tinha desativado, inclusive o tvlauncher do Google. O script **desativa de novo o tvlauncher do Google** (pesado, roda em segundo plano), deixa o Free My TV como reserva e aponta `set-home-activity` para a Prisma.
  - **Na TV**, o Projectivy também continua instalado como segunda reserva.
  - **Verificação obrigatória:** depois de reiniciar o aparelho, conferir que o Free My TV não tomou o Início de volta. Se tomar, plano B: desinstalar o Free My TV, deixar o tvlauncher do Google habilitado como reserva e aceitar o custo dele.
- `reverter.ps1`: devolve o Início ao Free My TV (estado de hoje) e desinstala a Prisma.
- A Prisma **não** desativa nenhum app e **não** usa ADB por dentro.

## 6. Metas de peso e desempenho

| Medida | Meta | Free My TV hoje (Mi Stick) |
|---|---|---|
| APK | ≤ 1 MB | ~1,6 MB |
| Memória da tela inicial (PSS) | ≤ 45 MB no Mi Stick | ~50 MB (36 + 14) |
| Processos em segundo plano | Nenhum | 2 processos + serviços |
| Abrir após apertar Home | ≤ 1 s | ~220 ms (medido pelo próprio app) |
| Rede | Clima a cada 30 min, só com a tela visível | Clima, cotações, atualizações |

Como: um processo só, nenhuma biblioteca, imagens dos ícones decodificadas pequenas e guardadas em cache, liberar memória em `onTrimMemory`, nenhum serviço, nenhuma animação contínua.

## 7. O que fica com quem constrói

- Estrutura de classes, nomes internos e organização dos arquivos.
- Valores finos de cor, opacidade e espaçamento dentro das faixas acima.
- Desenho exato dos papéis de parede gerados.
- Ícones da Central de Controle (desenhados em código ou SVG simples; licença livre).
- Como medir as metas da §6 nos aparelhos.

## 8. Personalização (respostas do usuário, 30/11/2026)

Essas escolhas **substituem** o que as seções anteriores disserem em contrário.

**Tudo personalizável pelo controle, nos Ajustes da Prisma:**
- **Relógio:** dois estilos à escolha: **vidro fino** (padrão, com borda arco-íris) e **sólido e grosso** (estilo pôster "iPhone 17 PRO"). Mais: tamanho, peso da fonte, 12h/24h, mostrar segundos.
- **Cores e vidro:** cor de destaque, intensidade do vidro, borda arco-íris ligada/desligada.
- **O que aparece:** ligar/desligar cada item: data, clima, previsão, tocando agora, status Wi-Fi/Bluetooth, memória livre, nome dos apps.
- **Disposição:** relógio à esquerda ou no centro; dock embaixo ou no meio; tamanho dos cartões.

**Extras na tela inicial (cada um pode ser desligado):**
- **Previsão do tempo** (próximas horas ou próximos dias, Open-Meteo).
- **Tocando agora** (o que está tocando, ex.: Spotify). Precisa de acesso a notificações/sessões de mídia, que o usuário libera nos ajustes do Android; sem isso, o item fica oculto.
- **Status Wi-Fi/Bluetooth** (ícones pequenos no canto).
- **Memória livre** (RAM disponível, lida de `ActivityManager.MemoryInfo`).

**Fundos:**
- **Prisma claro e escuro** (gerados por código, como na §5.4).
- **Cores sólidas:** **Preto**, **Branco** e **Azul escuro**. Para o vidro continuar visível sobre cor lisa, ele usa contorno e sombra mais fortes nesses fundos.
- **Troca automática junto com o tema:** fundo claro de dia, escuro à noite, no nascer e pôr do sol. O usuário escolhe qual fundo é o "de dia" e qual é o "de noite".
- **Foto do usuário: fora da v1** (não foi escolhida).

**Apps:**
- **Só a dock** de favoritos. Não há tela "Todos os apps". Nos Ajustes da Prisma, "Apps da dock" lista todos os apps instalados para escolher quais entram e em que ordem.
- Limite de apps na dock: **sem limite fixo de 7**; a dock rola para o lado se não couber. (Decisão do Claude, porque sem a tela de todos os apps a dock é o único jeito de abrir os apps pela Prisma.)
- **Esconder apps:** apps escondidos não aparecem na lista de escolha da dock (gerenciado nos ajustes).

**Movimento e som:**
- **Animação de foco** estilo Apple TV (1,10×, sombra, brilho).
- **Sons de clique** suaves ao navegar (curtos, carregados uma vez com `SoundPool`; liga/desliga).
- **Modo sem animação:** desliga todas as animações da Prisma.
- O "brilho que passa" pelo cartão **não** foi escolhido: fica fora.

**Protetor de tela (entra na v1, como `DreamService`):** personalizável, cada item liga/desliga:
- Relógio grande se movendo devagar (evita marcar a tela).
- Fundos Prisma mudando de cor bem devagar.
- Clima junto.
- Tela quase preta de madrugada.

**Timer de desligar e botão do controle: nas duas versões.**
- Na **Prisma Max**, usam o ADB que ela já tem (ex.: tecla de dormir).
- Na **Prisma comum**, usam um **serviço de acessibilidade** que o usuário ativa nos ajustes do Android (ele passa a ver as teclas do controle). Botão do controle: escolher uma tecla para abrir um app. Timer: ao fim do tempo, pôr a TV para dormir (via ação global de acessibilidade; **testar nos dois aparelhos**; se não funcionar sem ADB, o timer fica só na Max e o usuário é avisado).

**Prisma Max (acesso total) faz, além de desativar o lixo:**
- **Limpeza com 1 botão:** fecha apps em segundo plano e limpa cache.
- **Limpeza automática:** fecha os apps abertos quando o usuário volta para a tela inicial (sem fechar música tocando).
- **Desligar animações do sistema** (as três escalas de animação em 0).
- **Corrigir horário de verão:** nas TVs Android antigas com fuso de São Paulo, troca para um fuso sem horário de verão com o mesmo horário (ex.: America/Recife), como foi feito à mão nos dois aparelhos.

**Dock no estilo Apple TV (referência enviada pelo usuário; substitui o "cartão branco com ícone" da §5.1):**

```
 ╭──────────────────────────────────────────────────────────────╮
 │ [NETFLIX] [YouTube] [globoplay] [prime] [Disney+] [HBO] [tv] │  ← barra de vidro claro
 ╰──────────────────────────────────────────────────────────────╯
```

- A dock é uma **barra de vidro claro e fosco**, larga, de cantos bem arredondados (~40 px em 1080p), com pouco respiro interno.
- Cada app é um **cartão retangular 16:9** mostrando o **banner de TV do próprio app em cores cheias**, de ponta a ponta (Netflix preto, Globoplay laranja, Disney+ azul...). Cantos ~14 px, espaço curto entre os cartões (~16 px).
- Sem nome embaixo do cartão por padrão (o banner já tem o logo); o nome continua disponível nos ajustes ("nome dos apps").
- Banner vem de `ActivityInfo.getBannerResource()` / `PackageManager.getApplicationBanner()`. App sem banner: ícone centralizado num cartão branco.
- **Limite honesto:** o banner é escolhido por cada app. Na versão Android, o YouTube manda o banner **escuro** (na Apple TV ele é branco). A Prisma mostra o que o app fornece.
- Opção nos ajustes (personalização): **estilo do cartão**: "banner da marca" (padrão) ou "branco com ícone".

**Ao ligar e tela antiga (pedido do usuário, 30/11/2026):**
- Depois de instalada, a TV **liga direto na Prisma**: ela é o Início padrão, e um receptor de `BOOT_COMPLETED` abre a Prisma ao ligar (opção "Ao ligar" nos ajustes), cobrindo TVs como a TCL que abrem na última entrada.
- **Acessar a tela antiga, como no Free My TV:** na Central de Controle, "Tela antiga" abre qualquer outra tela inicial instalada (Free My TV, Projectivy, Início do Google). Trocar o Início padrão de volta é feito pelo PC (`trocar-inicio.ps1`); a troca de dentro da TV, sem PC, fica na Prisma Max (Fase 3), porque precisa de ADB.

**Fonte (decisão do usuário, 30/11/2026):**
- Padrão: **Inter** (SIL OFL), já ativa, embutida no APK só com os pesos usados (fino/ExtraLight para o relógio de vidro, Medium para texto, Bold/ExtraBold para títulos e relógio sólido).
- Ajuste fino para lembrar a SF Pro: espaçamento negativo nos tamanhos grandes, números tabulares no relógio (`tnum`), pesos como acima.
- **Fonte personalizada (opcional):** nos Ajustes da Prisma, "Fonte" → Inter (padrão) ou "Personalizada", que lê um `.otf`/`.ttf` que o próprio usuário copiou para uma pasta do aparelho (ex.: `Download/Prisma/fonte.otf`). Um script do PC (`enviar-fonte.ps1`) manda o arquivo. Se o arquivo falhar ao carregar, volta para a Inter.
- **A SF Pro não vai dentro do APK nem dos repositórios** (a licença da Apple só permite uso em software das plataformas Apple). O usuário pode usá-la por conta própria via "Fonte personalizada".

**Entrega final (pedido do usuário):** quando o projeto estiver pronto, criar **2 repositórios no GitHub**, cada um com README em português, **fotos demonstrativas** (capturas reais dos aparelhos, mais as maquetes) e descrição. A divisão exata (ex.: Prisma e Prisma Max, ou app e otimizador do PC), o nome, a conta e se ficam **públicos ou privados** serão confirmados com o usuário antes de publicar. Os créditos de licença (Free My TV, Glass TV, Inter, Open-Meteo) vão no README e no `NOTICE`.

**Fora da v1 por escolha do usuário:** pastas, tela de todos os apps, foto como fundo, backup de ajustes entre aparelhos, brilho que passa no cartão.
