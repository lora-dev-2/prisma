# Prisma — Fase 1 (tela inicial) Plano de Implementação

> **Para quem executa (agente):** SUB-SKILL OBRIGATÓRIA: usar superpowers:subagent-driven-development (recomendado) ou superpowers:executing-plans, tarefa por tarefa. Passos usam `- [ ]` para acompanhar.

**Objetivo:** construir a Prisma, uma tela inicial (launcher) ultra leve para Android TV no estilo Apple, que vira o Início da TV TCL e do Mi Stick e abre ao ligar o aparelho.

**Arquitetura:** app Android em Java puro, sem AndroidX e sem Gradle, compilado por um script PowerShell (aapt2 → javac → d8 → zipalign → apksigner). A lógica pura (tema, relógio, clima, dock, desfoque, regras) fica em `core/` sem nenhum `import android.*` e é testada no PC com JUnit 4. A parte Android (telas, serviços) é fina e verificada nos aparelhos por ADB, com prints e medições.

**Tecnologia:** Java 8 (fonte), Android SDK platform 34 + build-tools 34, minSdk 26 / targetSdk 34, JUnit 4.13.2 + Hamcrest 1.3 + org.json (só nos testes do PC), fonte Inter (SIL OFL), clima Open-Meteo.

**Spec:** `prisma/docs/design.md` (aprovado em 30/11/2026). Maquetes: `prisma/docs/mockups/01..04-*.png`.

**Escopo deste plano:** só a **Fase 1** (Prisma comum). A Fase 2 (otimizador pelo PC) e a Fase 3 (Prisma Max) terão planos próprios, escritos depois que a Fase 1 estiver rodando nos aparelhos.

## Restrições globais

- Pacote: `app.prisma.tv`; nome visível: **Prisma**. (A Max, na Fase 3, será `app.prisma.tv.max`.)
- minSdk **26**, targetSdk **34**, código Java **8**, **nenhuma biblioteca** no APK.
- Aparelhos: TV TCL (IP_DA_TV, interface 1280×720, Android 9) e Mi Stick (IP_DO_STICK, 1920×1080, Android 9). Ambos ~**960×540 dp** (confirmar com `wm density` na Tarefa 1).
- Valores do design em px de 1080p → dividir por 2 para dp. Área segura: **40 dp nas laterais, 30 dp em cima/embaixo**. Espaço entre itens: 20 dp.
- Foco: escala **1,10×** em **200 ms** com desaceleração; apertar OK: **0,96×** por 100 ms. Sem parallax contínuo. Sem "brilho que passa".
- Vidro só em: dock, botões redondos, Central de Controle, painel de ajustes, relógio de vidro, previsão e "tocando agora". Desfoque do fundo feito **uma vez** a 1/8 do tamanho (raio ~20 px, saturação ×1,3, brilho +5%) e salvo em arquivo.
- Metas (verificadas na Tarefa 13): APK **≤ 1 MB**; memória (PSS) da Prisma **≤ 45 MB** no Mi Stick; **nenhum serviço rodando** quando os extras estão desligados; clima a cada **30 min** e só com a tela visível.
- Interface 100% em **português**. Fonte **Inter** embutida (subconjunto latino). **SF Pro nunca** entra no APK nem no repositório.
- Créditos obrigatórios em `NOTICE`: Free My TV (MIT), Glass TV (MIT), Inter (SIL OFL), Open-Meteo (CC BY 4.0, com atribuição visível em "Sobre").
- A Prisma comum **não usa ADB por dentro** e não desativa apps.

## Foco de revisão

1. **Sem internet ao ligar a TV:** relógio e dock funcionam, clima/previsão somem, nada trava. → teste `WeatherParserTest.textoInvalidoDevolveNull` e `HomeView` não depende de clima (Tarefa 3 e 5).
2. **App da dock desinstalado:** some da dock sem erro. → teste `DockModelTest.pruneRemoveDesinstalados` (Tarefa 6).
3. **Virada do pôr do sol / sem dados de sol / meia-noite:** tema troca na hora certa; sem nascer/pôr usa 6h–18h. → testes `ThemeRuleTest.*` (Tarefa 2).
4. **Arquivo de fonte personalizada corrompido ou ausente:** volta para a Inter. → teste `FontPickTest.arquivoRuimUsaInter` (Tarefa 12).
5. **A Prisma quebra:** o usuário não fica sem Início. → `verificar.ps1` exige outra tela inicial habilitada (Tarefa 13) e "Tela antiga" abre um Início reserva (Tarefa 7).

---

## Estrutura de arquivos

```
prisma/
  AndroidManifest.xml
  res/values/strings.xml, res/xml/..., res/font/ (Inter subset)
  src/app/prisma/tv/
    core/            ← Java puro, testado no PC
      ClockText.java  ThemeRule.java  Theme.java
      Weather.java    WeatherParser.java  WeatherCodes.java
      Pixels.java     DockModel.java      Config.java  ConfigCodec.java
      SettingsLinks.java  InputRule.java  FontPick.java
    HomeActivity.java   HomeView.java   Glass.java   Wallpapers.java
    Banners.java        WeatherClient.java  SettingsActivity.java
    ControlPanel.java   PrismaDream.java    PrismaKeys.java (acessibilidade)
    NowPlaying.java (NotificationListenerService)  BootReceiver.java
    Prefs.java (SharedPreferences ↔ Config)
  test/app/prisma/tv/core/   ← JUnit
  scripts/
    build.ps1  test.ps1  instalar.ps1  trocar-inicio.ps1  reverter.ps1
    verificar.ps1  enviar-fonte.ps1
  NOTICE  README.md
```

Regra: tudo em `core/` compila com `javac` puro, sem `android.jar`.

---

### Tarefa 1: Ferramentas, esqueleto e build que instala no Mi Stick

**Arquivos:**
- Criar: `scripts/build.ps1`, `AndroidManifest.xml`, `src/app/prisma/tv/HomeActivity.java`, `res/values/strings.xml`, `.gitignore`

**Interfaces:**
- Produz: `scripts/build.ps1 [-Variant Prisma]` → gera `out/prisma.apk` assinado; `HomeActivity` registrada com `MAIN`+`HOME`+`DEFAULT`+`LEANBACK_LAUNCHER` e `ALL_APPS`.

- [ ] **Passo 1:** instalar o SDK (pedir ok ao usuário: ~300 MB) com as command-line tools: `sdkmanager "platforms;android-34" "build-tools;34.0.0"` em `%LOCALAPPDATA%\Android\Sdk`. Java 21 já existe.
- [ ] **Passo 2:** `git init` em `prisma/` (sem remoto, sem push). `.gitignore` com `out/`, `*.keystore`, `tools/`.
- [ ] **Passo 3:** escrever `build.ps1`: `aapt2 compile` + `aapt2 link` (`--min-sdk-version 26 --target-sdk-version 34`, `-I android.jar`), `javac -source 8 -target 8 -bootclasspath android.jar`, `java -cp d8.jar com.android.tools.r8.D8 --release --min-api 26`, adicionar `classes.dex`, `zipalign -p 4`, assinar com `java -jar apksigner.jar` usando `prisma.keystore` local (criada com `keytool` se faltar). Corrigir barras invertidas nos caminhos de assets (o aapt2 do Windows as grava; ver `FixAssets` do Free My TV).
- [ ] **Passo 4:** `HomeActivity` mínima mostrando "Prisma" centralizado.
- [ ] **Passo 5:** rodar `scripts/build.ps1`. Esperado: `out/prisma.apk` com menos de 50 KB.
- [ ] **Passo 6:** `adb -s IP_DO_STICK:5555 install -r out/prisma.apk` e `adb shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME`. Esperado: lista contém `app.prisma.tv/.HomeActivity`. Anotar `wm density` e `wm size` dos dois aparelhos no topo deste plano.
- [ ] **Passo 7:** commit `chore: esqueleto da Prisma e build sem Gradle`.

### Tarefa 2: Testes no PC, relógio e tema

**Arquivos:**
- Criar: `scripts/test.ps1`, `src/.../core/ClockText.java`, `core/Theme.java`, `core/ThemeRule.java`, `test/.../core/ClockTextTest.java`, `test/.../core/ThemeRuleTest.java`

**Interfaces:**
- Produz: `scripts/test.ps1` (baixa uma vez para `tools/` junit-4.13.2, hamcrest-core-1.3, json-20240303; compila `core/` + `test/`; roda `org.junit.runner.JUnitCore`).
- Produz: `ClockText.format(int h, int m, int s, boolean h24, boolean seconds) -> String`
- Produz: `enum Theme { LIGHT, DARK }`; `enum ThemeMode { AUTO, LIGHT, DARK }`; `ThemeRule.pick(ThemeMode mode, int nowMin, Integer sunriseMin, Integer sunsetMin) -> Theme` (minutos desde 0h; null = sem dado).

- [ ] **Passo 1: testes que falham**

```java
@Test public void formato24h() { assertEquals("20:15", ClockText.format(20,15,0,true,false)); }
@Test public void formato12h() { assertEquals("8:15", ClockText.format(20,15,0,false,false)); }
@Test public void meiaNoite12h() { assertEquals("12:00", ClockText.format(0,0,0,false,false)); }
@Test public void comSegundos() { assertEquals("20:15:07", ClockText.format(20,15,7,true,true)); }

@Test public void autoDiaEntreNascerEPor() { assertEquals(Theme.LIGHT, ThemeRule.pick(ThemeMode.AUTO, 12*60, 5*60+30, 18*60+40)); }
@Test public void autoNoiteNoMinutoDoPor() { assertEquals(Theme.DARK, ThemeRule.pick(ThemeMode.AUTO, 18*60+40, 5*60+30, 18*60+40)); }
@Test public void autoSemDadosUsa6a18() {
  assertEquals(Theme.LIGHT, ThemeRule.pick(ThemeMode.AUTO, 6*60, null, null));
  assertEquals(Theme.DARK,  ThemeRule.pick(ThemeMode.AUTO, 18*60, null, null)); }
@Test public void travadoIgnoraHorario() { assertEquals(Theme.DARK, ThemeRule.pick(ThemeMode.DARK, 12*60, 360, 1080)); }
```

- [ ] **Passo 2:** `scripts/test.ps1` → esperado: falha de compilação (classes não existem).
- [ ] **Passo 3:** implementar `ClockText` e `ThemeRule` (dia = `sunrise <= now < sunset`).
- [ ] **Passo 4:** `scripts/test.ps1` → esperado: `OK (8 tests)`.
- [ ] **Passo 5:** commit `feat(core): relógio e regra de tema`.

### Tarefa 3: Clima (Open-Meteo)

**Arquivos:**
- Criar: `core/Weather.java`, `core/WeatherParser.java`, `core/WeatherCodes.java`, `WeatherClient.java`, `test/.../core/WeatherParserTest.java`, `test/resources/openmeteo-bh.json` (resposta real gravada uma vez com `curl`)

**Interfaces:**
- Produz: `final class Weather { int tempNow; int code; boolean isDay; int max; int min; Integer sunriseMin; Integer sunsetMin; List<Hour> hours; List<Day> days; }` com `Hour{int hour,int temp,int code}`, `Day{String weekday,int max,int min,int code}`.
- Produz: `WeatherParser.parse(String json) -> Weather` (null se inválido); `WeatherCodes.describe(int code) -> String` em português; `WeatherCodes.icon(int code, boolean isDay) -> char` (glifo do ícone).
- Produz: `WeatherClient.fetch(double lat, double lon) -> String` (HttpURLConnection, timeout 8 s, sem bibliotecas), URL:
  `https://api.open-meteo.com/v1/forecast?latitude=LAT&longitude=LON&current=temperature_2m,weather_code,is_day&daily=temperature_2m_max,temperature_2m_min,sunrise,sunset,weather_code&hourly=temperature_2m,weather_code&timezone=auto&forecast_days=5&forecast_hours=6`
- Padrão: Belo Horizonte, lat **-19.92**, lon **-43.94**.

- [ ] **Passo 1: testes que falham**

```java
@Test public void lêTempAtualEMaxMin() {
  Weather w = WeatherParser.parse(fixture("openmeteo-bh.json"));
  assertNotNull(w); assertTrue(w.max >= w.min); assertEquals(5, w.days.size()); }
@Test public void lêNascerEPorEmMinutos() { Weather w = WeatherParser.parse(fixture("openmeteo-bh.json"));
  assertTrue(w.sunriseMin > 4*60 && w.sunriseMin < 7*60); }
@Test public void textoInvalidoDevolveNull() { assertNull(WeatherParser.parse("")); assertNull(WeatherParser.parse("{oops")); }
@Test public void codigosEmPortugues() { assertEquals("Céu limpo", WeatherCodes.describe(0)); assertEquals("Chuva", WeatherCodes.describe(63)); assertEquals("Nublado", WeatherCodes.describe(3)); }
```

- [ ] **Passo 2:** `test.ps1` → falha.
- [ ] **Passo 3:** implementar com `org.json` (no PC vem do jar de teste; no Android, do sistema). Temperaturas arredondadas.
- [ ] **Passo 4:** `test.ps1` → passa.
- [ ] **Passo 5:** commit `feat(core): clima Open-Meteo`.

### Tarefa 4: Desfoque, fundos e vidro

**Arquivos:**
- Criar: `core/Pixels.java`, `Wallpapers.java`, `Glass.java`, `test/.../core/PixelsTest.java`

**Interfaces:**
- Produz: `Pixels.downscale(int[] src, int w, int h, int factor) -> int[]`; `Pixels.blur(int[] px, int w, int h, int radius)` (stack blur, no lugar); `Pixels.tune(int[] px, float saturation, float brightness)`; `Pixels.fit(int w, int h, int maxSide) -> int[]{w,h}`.
- Produz: `enum Wallpaper { PRISMA_LIGHT, PRISMA_DARK, BLACK, WHITE, NAVY }`; `Wallpapers.render(Context c, Wallpaper wp, int w, int h) -> Bitmap` (claro: branco gelo `#F3F4F7` com manchas lilás `#D9D3FF`, azul `#CFE6FF`, pêssego `#FFE1CF`, menta `#D6F3EC`; escuro: gradiente `#081427`→`#0B1F3C`→`#06101F` com ondas `rgba(120,180,255,.16)`; sólidos `#000000`, `#FFFFFF`, `#0B1F3C`). Resultado e versão desfocada salvos em `filesDir/wall-<nome>.png` e `blur-<nome>.png`.
- Produz: `Glass.draw(Canvas c, RectF r, float radius, Theme t, float strength)`: desenha o pedaço do `blur` alinhado à posição na tela + preenchimento (claro: branco 55–65% × `strength`; escuro: preto 35–45%) + linha de brilho no topo (branco 70%→0) + contorno 15% branco + sombra 9-patch (preto 20%, 12 dp, desloc. 4 dp). Em fundos sólidos: contorno e sombra mais fortes. `Glass.prismEdge(Canvas, RectF, radius)` desenha a borda arco-íris (`#FF78AA`, `#FFD66E`, `#78EBD2`, `#8CAAFF`).

- [ ] **Passo 1: testes que falham**

```java
@Test public void downscaleReduzTamanho() { assertEquals(4, Pixels.downscale(new int[64], 8, 8, 4).length); }
@Test public void blurNaoMudaCorUniforme() { int[] p = fill(16*16, 0xFF336699); Pixels.blur(p,16,16,5); assertEquals(0xFF336699, p[100]); }
@Test public void blurSuavizaBorda() { int[] p = half(16,16,0xFF000000,0xFFFFFFFF); Pixels.blur(p,16,16,3);
  int mid = p[8*16+8] & 0xFF; assertTrue(mid > 20 && mid < 235); }
@Test public void fitMantemProporcao() { assertArrayEquals(new int[]{640,360}, Pixels.fit(1920,1080,640)); }
```

- [ ] **Passo 2:** `test.ps1` → falha.  **Passo 3:** implementar `Pixels`.  **Passo 4:** `test.ps1` → passa.
- [ ] **Passo 5:** implementar `Wallpapers` e `Glass`; em `HomeActivity` provisória, desenhar fundo claro + um retângulo de vidro; instalar no Mi Stick e tirar print (`adb shell screencap`). Esperado: vidro visível sobre as manchas, parecido com a maquete 01.
- [ ] **Passo 6:** commit `feat: fundos Prisma e vidro sem desfoque em tempo real`.

### Tarefa 5: Tela inicial (relógio, info, botões, status)

**Arquivos:**
- Criar: `HomeView.java`, `res/font/` (Inter subconjunto), `scripts/fonte-subset.ps1`
- Modificar: `HomeActivity.java`

**Interfaces:**
- Consome: `ClockText`, `ThemeRule`, `Weather`, `Glass`, `Wallpapers`, `Config` (Tarefa 8; até lá, valores padrão).
- Produz: `HomeView extends View`: desenha fundo, linha de info (data por extenso + clima + cidade), relógio (`ClockStyle.GLASS` fino Inter ExtraLight / `ClockStyle.SOLID` Inter ExtraBold, números tabulares, espaçamento negativo), botões redondos de vidro no topo direito (Entradas, só se houver; Central de Controle) e status (Wi-Fi, Bluetooth, RAM livre via `ActivityManager.MemoryInfo.availMem`). Atualiza **1× por minuto** (com segundos ligado: 1×/s só no texto do relógio). Disposição: relógio à esquerda (padrão) ou centro.

- [ ] **Passo 1:** gerar a fonte: `python -m pip install fonttools` (pedir ok) e `pyftsubset` da Inter 4.1 (baixar `Inter-4.1.zip` de github.com/rsms/inter, com ok do usuário) nos pesos ExtraLight, Medium, Bold e ExtraBold, só Latin + números + `°·:`. Esperado: 4 arquivos somando < 250 KB.
- [ ] **Passo 2:** implementar `HomeView`; sem clima (null), a info mostra só a data.
- [ ] **Passo 3:** build, instalar no Mi Stick, `adb shell am start -n app.prisma.tv/.HomeActivity`, print. Esperado: comparável à maquete 01 sem a dock (margens 40 dp, relógio não encosta na data nem na previsão).
- [ ] **Passo 4:** mesmo na TV TCL (720p). Esperado: mesma composição, nada cortado.
- [ ] **Passo 5:** commit `feat: tela inicial com relógio de vidro`.

### Tarefa 6: Dock estilo Apple TV

**Arquivos:**
- Criar: `core/DockModel.java`, `Banners.java`, `test/.../core/DockModelTest.java`
- Modificar: `HomeView.java`

**Interfaces:**
- Produz: `DockModel(List<String> order, Set<String> hidden)`; métodos `add(String)`, `remove(String)`, `moveLeft(String)`, `moveRight(String)`, `hide(String)`, `unhide(String)`, `prune(Set<String> installed)`, `visible() -> List<String>`, `encode() -> String`, `static decode(String) -> DockModel`.
- Produz: `Banners.load(Context, String pkg, int wPx, int hPx) -> Bitmap` (banner de TV via `ActivityInfo.getBannerResource()`/`PackageManager.getApplicationBanner`, decodificado já no tamanho; sem banner → ícone centralizado em cartão branco); cache em memória LRU de no máx. 12 itens.
- Cartões 16:9 de **120×68 dp**, cantos **9 dp**, espaço **10 dp**, barra de vidro com cantos **22 dp** e respiro **10 dp**, centralizada embaixo dentro da área segura. Rola para o lado se não couber. Foco 1,10× / 200 ms, sombra maior e contorno branco. Sons: `playSoundEffect(SoundEffectConstants.NAVIGATION_LEFT/RIGHT)` e `CLICK` quando ligados. OK abre o app (`getLeanbackLaunchIntentForPackage`, senão `getLaunchIntentForPackage`). Menu/OK longo: mover ←/→, tirar da dock, informações do app (`ACTION_APPLICATION_DETAILS_SETTINGS`). Voltar na tela inicial não faz nada.
- Padrão inicial: apps instalados entre `com.netflix.ninja`, `com.google.android.youtube.tv`, `com.globo.globotv`, `com.disney.disneyplus`, `com.spotify.tv.android`, nessa ordem.

- [ ] **Passo 1: testes que falham**

```java
@Test public void codificaEDecodifica() { DockModel d = new DockModel(list("a","b"), set("c"));
  assertEquals(d.visible(), DockModel.decode(d.encode()).visible()); }
@Test public void moverParaDireita() { DockModel d = new DockModel(list("a","b","c"), set()); d.moveRight("a"); assertEquals(list("b","a","c"), d.visible()); }
@Test public void pruneRemoveDesinstalados() { DockModel d = new DockModel(list("a","b"), set()); d.prune(set("b")); assertEquals(list("b"), d.visible()); }
@Test public void escondidoNaoApareceMesmoNaOrdem() { DockModel d = new DockModel(list("a","b"), set("a")); assertEquals(list("b"), d.visible()); }
@Test public void addNaoDuplica() { DockModel d = new DockModel(list("a"), set()); d.add("a"); assertEquals(1, d.visible().size()); }
```

- [ ] **Passo 2:** `test.ps1` → falha.  **Passo 3:** implementar `DockModel`.  **Passo 4:** `test.ps1` → passa.
- [ ] **Passo 5:** implementar `Banners` e a dock no `HomeView`; instalar; navegar com `adb shell input keyevent` (DPAD_RIGHT, CENTER) e conferir por print e `dumpsys activity` que o app certo abriu.
- [ ] **Passo 6:** commit `feat: dock de vidro com banners das marcas`.

### Tarefa 7: Central de Controle, entradas e "Tela antiga"

**Arquivos:**
- Criar: `core/SettingsLinks.java`, `core/InputRule.java`, `ControlPanel.java`, `test/.../core/SettingsLinksTest.java`, `test/.../core/InputRuleTest.java`

**Interfaces:**
- Produz: `enum Link { WIFI, BLUETOOTH, SOUND, DISPLAY, DATETIME, STORAGE, APPS, ALL }`; `SettingsLinks.chain(Link) -> List<String[]>` (cada item `{action, packageOuNull, componenteOuNull}`, na ordem de tentativa; todo item termina em `android.settings.SETTINGS` e depois `com.android.tv.settings/.MainSettings`). Valores:
  - WIFI: `android.settings.WIFI_SETTINGS`
  - BLUETOOTH: `com.google.android.intent.action.CONNECT_INPUT`
  - SOUND: `android.settings.SOUND_SETTINGS`
  - DISPLAY: `android.settings.DISPLAY_SETTINGS` com pacote `com.android.tv.settings`, depois sem pacote
  - DATETIME: `android.settings.DATE_SETTINGS`; STORAGE: `android.settings.INTERNAL_STORAGE_SETTINGS`; APPS: `android.settings.MANAGE_APPLICATIONS_SETTINGS`
- Produz: `InputRule.isConnected(int state, boolean isTcl) -> boolean` (TCL: só `INPUT_STATE_CONNECTED`=0; outros: 0 ou `CONNECTED_STANDBY`=1); `InputRule.keep(int type, String parentId) -> boolean` (só HDMI=1007 sem pai).
- Produz: `ControlPanel`: painel de vidro que entra pela direita dentro da `HomeActivity` (não é outra activity), grade 2 colunas com ícone ao lado do texto (maquete 03), mostra só links que resolvem (`resolveActivity`), cada abertura em `try/catch ActivityNotFoundException`. Blocos: Wi-Fi (nome da rede), Bluetooth, Som, Tela, **Entradas** (só se houver; lista de `TvInputManager` + "TV ao vivo" `com.tcl.tv`), **Timer** (Tarefa 11), Data e hora, Armazenamento, Ajustes da Prisma, Todos os ajustes, **Tela antiga**.
- **Tela antiga:** lista as outras activities `HOME` habilitadas (exceto a Prisma) e abre a escolhida (ex.: Free My TV, Projectivy, Início do Google). Não muda o Início padrão (isso é `trocar-inicio.ps1`, Tarefa 13; troca dentro da TV fica para a Prisma Max).

- [ ] **Passo 1: testes que falham**

```java
@Test public void todaCadeiaTerminaEmAjustes() { for (Link l : Link.values()) {
  List<String[]> c = SettingsLinks.chain(l); assertEquals("android.settings.SETTINGS", c.get(c.size()-2)[0]); } }
@Test public void wifiComecaPeloWifi() { assertEquals("android.settings.WIFI_SETTINGS", SettingsLinks.chain(Link.WIFI).get(0)[0]); }
@Test public void tclStandbyNaoContaComoConectado() { assertFalse(InputRule.isConnected(1, true)); assertTrue(InputRule.isConnected(1, false)); }
@Test public void soHdmiSemPai() { assertTrue(InputRule.keep(1007, null)); assertFalse(InputRule.keep(1007, "pai")); assertFalse(InputRule.keep(0, null)); }
```

- [ ] **Passo 2–4:** falha → implementar → passa.
- [ ] **Passo 5:** no Mi Stick e na TV, abrir cada bloco por `input keyevent` e conferir com `dumpsys activity activities | grep mResumedActivity` que abriu a tela certa. Anotar quais intents cada aparelho aceitou. Na TV, conferir que "Entradas" lista as HDMI; no Mi Stick, que o botão some.
- [ ] **Passo 6:** commit `feat: Central de Controle, entradas e tela antiga`.

### Tarefa 8: Configurações e Ajustes da Prisma

**Arquivos:**
- Criar: `core/Config.java`, `core/ConfigCodec.java`, `Prefs.java`, `SettingsActivity.java`, `test/.../core/ConfigCodecTest.java`

**Interfaces:**
- Produz: `Config` com campos e padrões: `themeMode=AUTO`, `wallDay=PRISMA_LIGHT`, `wallNight=PRISMA_DARK`, `clockStyle=GLASS`, `clockScale=1.0f` (0,7–1,3), `clockWeight=200`, `h24=true`, `seconds=false`, `accent=#1F6BFF`, `glassStrength=1.0f` (0,5–1,5), `prismEdge=true`, `show{Date,Weather,Forecast,NowPlaying,Status,Ram,AppNames}` (padrão: true,true,true,false,true,false,false), `forecastMode=HOURS`, `clockPos=LEFT`, `dockPos=BOTTOM`, `cardSize=1.0f`, `cardStyle=BANNER`, `animations=true`, `sounds=true`, `city="Belo Horizonte"`, `lat=-19.92`, `lon=-43.94`, `font=INTER`, `bootToHome=true`, `dock` (string do `DockModel`).
- Produz: `ConfigCodec.toMap(Config) -> Map<String,String>`, `ConfigCodec.fromMap(Map<String,String>) -> Config` (chave desconhecida ignorada; valor inválido → padrão). `Prefs.load(Context) -> Config`, `Prefs.save(Context, Config)`.
- `SettingsActivity`: lista de vidro navegável com D-pad, grupos: **Relógio** (estilo, tamanho, peso, 12/24h, segundos), **Cores e vidro** (destaque, intensidade, borda arco-íris), **O que aparece** (data, clima, previsão + modo, tocando agora, status, RAM, nome dos apps), **Disposição** (relógio esquerda/centro, dock embaixo/meio, tamanho dos cartões, estilo do cartão), **Fundo e tema** (tema, fundo de dia, fundo de noite), **Dock e apps** (todos os apps instalados: na dock / fora / escondido, ordem), **Movimento e som** (animações, sons), **Cidade** (busca `https://geocoding-api.open-meteo.com/v1/search?count=8&language=pt&format=json&name=`), **Fonte** (Inter / Personalizada), **Ao ligar** (Início da Prisma / não mudar), **Protetor de tela**, **Sobre** (versão, créditos e "Dados de clima: Open-Meteo.com").

- [ ] **Passo 1: testes que falham**

```java
@Test public void idaEVolta() { Config c = new Config(); c.h24 = false; c.clockScale = 1.2f;
  Config d = ConfigCodec.fromMap(ConfigCodec.toMap(c)); assertFalse(d.h24); assertEquals(1.2f, d.clockScale, 0.001); }
@Test public void valorInvalidoVoltaAoPadrao() { Map<String,String> m = new HashMap<>(); m.put("clockScale","abc");
  assertEquals(1.0f, ConfigCodec.fromMap(m).clockScale, 0.001); }
@Test public void escalaForaDoLimiteEhCortada() { Map<String,String> m = new HashMap<>(); m.put("clockScale","9");
  assertEquals(1.3f, ConfigCodec.fromMap(m).clockScale, 0.001); }
@Test public void mapaVazioDaPadroes() { Config c = ConfigCodec.fromMap(new HashMap<>()); assertEquals(ThemeMode.AUTO, c.themeMode); assertTrue(c.h24); }
```

- [ ] **Passo 2–4:** falha → implementar → passa.
- [ ] **Passo 5:** ligar `HomeView`/dock/fundos ao `Config`. No aparelho, trocar 3 opções (estilo do relógio, fundo de noite, posição do relógio) e conferir por print que a tela inicial muda ao voltar.
- [ ] **Passo 6:** commit `feat: Ajustes da Prisma e personalização`.

### Tarefa 9: Extras (previsão, tocando agora, status, RAM)

**Arquivos:**
- Criar: `NowPlaying.java` (NotificationListenerService)
- Modificar: `HomeView.java`, `AndroidManifest.xml`

**Interfaces:**
- Consome: `Weather.hours/days`, `Config.show*`.
- Previsão: até 5 cartões de vidro (horas ou dias) alinhados à esquerda na mesma linha de base do "tocando agora" (maquete 01). Clima buscado ao abrir/voltar à tela se a última busca tiver mais de **30 min**; nunca em segundo plano.
- Tocando agora: `NowPlaying` lê `MediaSessionManager.getActiveSessions` (título + app) e avisa a `HomeActivity` por broadcast local; só existe se o usuário ativar o acesso a notificações (Ajustes mostra o atalho `android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS`). Sem acesso: item oculto. O serviço fica **desabilitado no manifest por padrão** e é ligado por `setComponentEnabledSetting` só quando o usuário liga o item.

- [ ] **Passo 1:** implementar; com `showNowPlaying=false`, conferir `adb shell dumpsys activity services app.prisma.tv` → nenhum serviço.
- [ ] **Passo 2:** ligar o item, liberar o acesso, tocar algo no Spotify da TV e conferir por print.
- [ ] **Passo 3:** commit `feat: previsão, tocando agora, status e memória`.

### Tarefa 10: Protetor de tela

**Arquivos:**
- Criar: `PrismaDream.java`, `res/xml/dream.xml`
- Modificar: `AndroidManifest.xml`

**Interfaces:**
- `PrismaDream extends DreamService`: relógio grande (estilo do `Config`) que muda de posição a cada **60 s** com fade de 1 s; fundo Prisma com a cor girando devagar (troca de matiz a cada 10 s, 2 s de transição) se ligado; clima se ligado; entre **0h e 6h** (configurável) quase preto: fundo `#000`, relógio a 25% de opacidade. Itens controlados por `Config.dream*`.

- [ ] **Passo 1:** implementar; definir como protetor: `adb shell settings put secure screensaver_components app.prisma.tv/.PrismaDream` (o script de instalação faz isso; o usuário também pode escolher no Android).
- [ ] **Passo 2:** `adb shell am start -n com.android.systemui/.Somnambulator` e print. Esperado: relógio sobre o fundo; memória da Prisma ≤ 45 MB durante o protetor.
- [ ] **Passo 3:** commit `feat: protetor de tela personalizável`.

### Tarefa 11: Botão do controle e timer (acessibilidade)

**Arquivos:**
- Criar: `PrismaKeys.java` (AccessibilityService), `res/xml/keys.xml`
- Modificar: `SettingsActivity.java`, `ControlPanel.java`

**Interfaces:**
- `res/xml/keys.xml`: `canRequestFilterKeyEvents=true`, sem leitura de conteúdo de janela, descrição em português ("A Prisma só lê as teclas do controle para o botão personalizado e o timer").
- Botão: o usuário escolhe uma tecla (captura a próxima tecla) e um app; `onKeyEvent` abre o app nessa tecla e consome o evento. Todas as outras teclas passam.
- Timer: 15/30/60/90/120 min ou desligado. Ao fim: `performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)` (API 28). Se o serviço não estiver ativo, o bloco mostra "Ativar nos ajustes de acessibilidade" e abre `android.settings.ACCESSIBILITY_SETTINGS`.

- [ ] **Passo 1:** implementar; ativar o serviço no Mi Stick e na TV.
- [ ] **Passo 2:** testar o timer com 1 min (opção oculta de teste). **Verificar se a TV realmente dorme** nos dois aparelhos. Se não dormir sem ADB: esconder o timer na Prisma comum, mostrar "Disponível na Prisma Max" e registrar no plano da Fase 3.
- [ ] **Passo 3:** testar o botão (ex.: tecla de cor/atalho do controle → Disney+).
- [ ] **Passo 4:** commit `feat: botão do controle e timer por acessibilidade`.

### Tarefa 12: Abrir ao ligar e fonte personalizada

**Arquivos:**
- Criar: `BootReceiver.java`, `core/FontPick.java`, `scripts/enviar-fonte.ps1`, `test/.../core/FontPickTest.java`

**Interfaces:**
- `BootReceiver` (`BOOT_COMPLETED`, e `LOCKED_BOOT_COMPLETED` se precisar): se `Config.bootToHome`, inicia `HomeActivity` com `FLAG_ACTIVITY_NEW_TASK` (permitido no Android 9). Cobre TVs como a TCL que abrem na última entrada ao ligar.
- `FontPick.choose(String mode, boolean fileExists, long fileSize) -> String` retorna `"INTER"` ou `"CUSTOM"`; `CUSTOM` só se o arquivo existe e tem entre 10 KB e 20 MB. Na Android, `Typeface.createFromFile` em `try/catch`; erro → Inter.
- Pasta da fonte: `/sdcard/Download/Prisma/fonte.otf` ou `fonte.ttf`. `enviar-fonte.ps1 -Arquivo <caminho> -Aparelho <ip>` faz `adb push` para essa pasta.

- [ ] **Passo 1: testes que falham**

```java
@Test public void arquivoRuimUsaInter() { assertEquals("INTER", FontPick.choose("CUSTOM", true, 100)); assertEquals("INTER", FontPick.choose("CUSTOM", false, 0)); }
@Test public void arquivoBomUsaPersonalizada() { assertEquals("CUSTOM", FontPick.choose("CUSTOM", true, 300_000)); }
@Test public void modoInterSempreInter() { assertEquals("INTER", FontPick.choose("INTER", true, 300_000)); }
```

- [ ] **Passo 2–4:** falha → implementar → passa.
- [ ] **Passo 5:** reiniciar a TV TCL (`adb reboot`) e conferir, depois de ligar, que a tela aberta é a Prisma (`dumpsys activity`). Repetir no Mi Stick.
- [ ] **Passo 6:** commit `feat: abrir ao ligar e fonte personalizada`.

### Tarefa 13: Instalar, trocar Início, reverter e medir

**Arquivos:**
- Criar: `scripts/instalar.ps1`, `scripts/trocar-inicio.ps1`, `scripts/reverter.ps1`, `scripts/verificar.ps1`

**Interfaces:**
- `instalar.ps1 -Aparelho <ip>`: conecta; instala o APK; se o Free My TV estiver instalado e em modo "Free", guia o usuário a pôr em "Original" (abre a tela dele e espera confirmação); desativa de novo `com.google.android.tvlauncher` se o Free My TV o reativou; `cmd package set-home-activity app.prisma.tv/.HomeActivity`; define o protetor de tela; aperta Home; roda `verificar.ps1`.
- `trocar-inicio.ps1 -Aparelho <ip> -Para Prisma|Antiga`: `Antiga` aponta o Início para o Free My TV (ou para o reserva disponível); `Prisma` volta para a Prisma.
- `reverter.ps1 -Aparelho <ip>`: Início de volta ao Free My TV no modo de hoje, protetor original, desinstala a Prisma.
- `verificar.ps1 -Aparelho <ip>` imprime OK/FALHA para: APK ≤ 1 MB; `resolve-activity` HOME = Prisma; **existe outra activity HOME habilitada** (reserva); PSS de `app.prisma.tv` ≤ 45 MB (Mi Stick) após abrir, navegar 30 s e voltar; nenhum serviço da Prisma ativo com extras desligados; Home abre em ≤ 1 s (medir com `am start -W`).

- [ ] **Passo 1:** escrever os scripts.
- [ ] **Passo 2:** rodar `instalar.ps1` no Mi Stick, depois `adb reboot`. Esperado: liga direto na Prisma e o Free My TV **não** toma o Início de volta. Se tomar: aplicar o plano B do design (desinstalar o Free My TV, deixar o Início do Google habilitado como reserva) e anotar.
- [ ] **Passo 3:** `verificar.ps1` → tudo OK. Repetir na TV TCL.
- [ ] **Passo 4:** testar `trocar-inicio.ps1 -Para Antiga` e `-Para Prisma`, e `reverter.ps1` seguido de `instalar.ps1` de novo.
- [ ] **Passo 5:** commit `feat: scripts de instalação, troca e reversão`.

### Tarefa 14: Créditos, README e fotos para os repositórios

**Arquivos:**
- Criar: `NOTICE`, `README.md`, `docs/fotos/*.png`

- [ ] **Passo 1:** `NOTICE` com os textos de licença de Free My TV (MIT), Glass TV (MIT), Inter (SIL OFL 1.1) e a atribuição do Open-Meteo (CC BY 4.0).
- [ ] **Passo 2:** prints reais (`adb shell screencap`) dos dois aparelhos: início claro, início escuro, Central de Controle, ajustes, protetor de tela.
- [ ] **Passo 3:** `README.md` em português: o que é, fotos, requisitos (Android TV 8+), instalar, trocar Início, reverter, fonte personalizada, créditos. **Pedido do usuário:** trocar no README as maquetes (`docs/mockups/*.png`) pelos **prints reais do app** (`docs/fotos/*.png`); as maquetes continuam no repositório só como referência de design. Antes de publicar, conferir que os prints não mostram dados pessoais (nome do Wi-Fi, IPs, contas).
- [ ] **Passo 4:** commit `docs: README, créditos e fotos`.
- [ ] **Passo 5:** **não publicar.** A criação dos 2 repositórios no GitHub (nomes, conta, público ou privado) é confirmada com o usuário no fim do projeto inteiro (Fases 1–3).
