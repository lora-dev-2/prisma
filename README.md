# Prisma 🌈

**Uma tela inicial ultra leve para Android TV, no estilo Apple.**
Relógio gigante de vidro, dock no estilo Apple TV, Central de Controle, tema claro de dia e escuro à noite e tudo personalizável pelo controle remoto.

![Início, tema claro, relógio de vidro](docs/fotos/inicio-claro.png)

*Prints reais, tirados num Xiaomi Mi TV Stick (Android 9, 1 GB de RAM).*

## Por que a Prisma

As telas iniciais que vêm nas TVs Android são pesadas, cheias de propaganda e lentas em aparelhos com pouca memória. A Prisma é o contrário:

| Medida (Mi TV Stick) | Prisma | Meta |
|---|---|---|
| Tamanho do APK | **165 KB** | até 1 MB |
| Memória em uso | **~22–33 MB** | até 45 MB |
| Abrir pelo botão Home | **~15–40 ms** | até 1 s |
| Quadro da animação de foco da dock | **~5 ms** (antes 53 ms) | até 20 ms |
| Bibliotecas e processos em segundo plano | **nenhum** | nenhum |

## Prints

| Tema escuro, relógio sólido | Central de Controle |
|---|---|
| ![Início escuro](docs/fotos/inicio-escuro.png) | ![Central de Controle](docs/fotos/central-de-controle.png) |

| Ajustes da Prisma | Protetor de tela |
|---|---|
| ![Ajustes](docs/fotos/ajustes.png) | ![Protetor de tela](docs/fotos/protetor-de-tela.png) |

## O que vem na Prisma

- **Relógio gigante** em dois estilos: vidro fino com borda arco-íris, ou sólido e grosso; tamanho, 12/24 h, segundos, à esquerda ou no centro.
- **Data, clima e previsão** (Open-Meteo, sem chave), ícones de Wi-Fi e Bluetooth, memória livre. Cada item liga e desliga.
- **Dock de vidro** com os banners das marcas, foco no estilo Apple TV, ordem e apps escondidos pelos ajustes.
- **Central de Controle** com Wi-Fi, Bluetooth, som, tela, entradas HDMI (TVs), data e hora, armazenamento, todos os ajustes e **"Tela antiga"**.
- **Tema automático** pelo nascer e pôr do sol, com fundos Prisma claro e escuro, preto, branco e azul escuro.
- **Abre sozinha ao ligar a TV** e tem **protetor de tela** personalizável.
- **Botão do controle** que abre um app escolhido (serviço de acessibilidade que só lê teclas).
- **Fonte personalizada** opcional: a Prisma usa a Inter, e você pode colocar outra fonte só no seu aparelho.

**Limites conhecidos do Android TV (sem acesso especial):**
- **Timer de desligar:** o Android não deixa um app comum pôr a TV para dormir. Vai para a **Prisma Max** (com acesso total).
- **"Tocando agora":** não funciona em aparelhos marcados como de pouca memória (como o Mi TV Stick).

## Instalar

Precisa de um PC com Windows, o [ADB](https://developer.android.com/tools/releases/platform-tools) e a **depuração** ligada na TV (Opções do desenvolvedor). O PC e a TV têm que estar na mesma rede. Na primeira vez, a TV pergunta se permite a depuração: aceite.

### Jeito rápido (sem montar nada)

1. Baixe o **[`prisma.apk`](https://github.com/lora-dev-2/prisma/releases/latest/download/prisma.apk)** (sempre a versão mais nova; o que mudou em cada uma está em [versões](https://github.com/lora-dev-2/prisma/releases)).
2. Baixe este repositório em **Code → Download ZIP** e descompacte (os scripts ficam na pasta `scripts`).
3. Na pasta descompactada, rode (troque pelo IP da sua TV e pelo caminho onde salvou o APK):

```powershell
powershell -ExecutionPolicy Bypass -File scripts\instalar.ps1 -Aparelho 192.168.0.10 -Apk "$HOME\Downloads\prisma.apk" -Teclas
```

Para atualizar depois, é só baixar o `prisma.apk` novo e rodar o mesmo comando: seus ajustes continuam. O script instala a Prisma, deixa ela como **Início**, liga o protetor de tela e anota o que mudou, para dar para voltar depois (veja abaixo). O IP da TV fica em Configurações → Rede.

### Montando o APK você mesmo

```powershell
# 1. montar o APK (JDK 17+ e Android SDK: build-tools 35, platform 34)
powershell -File scripts\build.ps1

# 2. instalar e virar o Início (troque pelo IP da sua TV)
powershell -File scripts\instalar.ps1 -Aparelho 192.168.0.10 -Teclas

# conferir
powershell -File scripts\verificar.ps1 -Aparelho 192.168.0.10

# medir a fluidez das animações (dock e Central de Controle)
powershell -File scripts\medir-fluidez.ps1 -Aparelho 192.168.0.10
```

## Voltar para a tela antiga ou desinstalar

```powershell
# só trocar o Início (sem desinstalar)
powershell -File scripts\trocar-inicio.ps1 -Aparelho 192.168.0.10 -Para Antiga

# desfazer tudo e desinstalar
powershell -File scripts\reverter.ps1 -Aparelho 192.168.0.10
```

Pela própria TV, a Central de Controle tem **"Tela antiga"**, que abre outra tela inicial instalada. Em aparelhos onde a instalação precisou desativar a tela de fábrica (ex.: Mi TV Stick), não sobra outra tela na TV: a volta é **pelo PC**, com `trocar-inicio.ps1 -Para Antiga`. O `instalar.ps1` guarda o estado de antes só na primeira vez, então rodar de novo não apaga o caminho de volta; o `reverter.ps1` só desinstala depois de confirmar que a tela antiga voltou.

## Fonte personalizada (opcional)

```powershell
powershell -File scripts\enviar-fonte.ps1 -Arquivo C:\caminho\MinhaFonte.otf -Aparelho 192.168.0.10
```

Depois, em **Ajustes da Prisma > Fonte**, escolha **Personalizada**. A fonte fica só no seu aparelho e não vai no app.

## Desenvolvimento

- Java puro, **sem AndroidX e sem Gradle**: `scripts\build.ps1` (aapt2 → javac → d8 → zipalign → apksigner).
- Lógica pura em `src/app/prisma/tv/core/`, testada no PC com JUnit: `scripts\test.ps1`. Build + testes: `scripts\check.ps1`.
- [Design](docs/design.md) · [Plano da Fase 1](docs/plans/2026-11-30-prisma-fase1.md) · [Maquetes](docs/mockups/)

## Próximas fases

- **Fase 2:** [prisma-otimizador](https://github.com/lora-dev-2/prisma-otimizador), um otimizador universal pelo PC.
- **Fase 3:** **Prisma Max**, com acesso total: otimizar pela própria TV, timer de desligar e troca do Início sem PC.

## Créditos

Veja [NOTICE](NOTICE). Referências: [Free My TV](https://github.com/simbasjungles/free-my-tv) (MIT) e [Glass TV](https://github.com/cocombee/glass-tv) (MIT); fonte [Inter](https://rsms.me/inter/) (SIL OFL 1.1); dados de clima [Open-Meteo.com](https://open-meteo.com/) (CC BY 4.0).
A Prisma não usa fontes, imagens nem marcas da Apple e não tem relação com a Apple.

Licença: [MIT](LICENSE).
