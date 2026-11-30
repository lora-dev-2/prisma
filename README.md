# Prisma 🌈

**Uma tela inicial ultra leve para Android TV, no estilo Apple.**
Relógio gigante de vidro, dock no estilo Apple TV, Central de Controle, tema claro de dia e escuro à noite, e tudo personalizável pelo controle remoto.

> 🚧 **Em desenvolvimento.** Este repositório tem, por enquanto, o design, o plano de implementação e as imagens de referência. O código entra conforme for sendo feito.

![Início, tema claro](docs/mockups/01-inicio-claro.png)

## Por que a Prisma

As telas iniciais que vêm nas TVs Android são pesadas, cheias de propaganda e lentas em aparelhos com pouca memória. A Prisma quer ser o contrário:

- **Leve de verdade:** APK de até 1 MB e até 45 MB de memória, sem bibliotecas e sem processos em segundo plano.
- **Bonita:** vidro fosco, tipografia grande e firme, fundos próprios no estilo Apple.
- **Completa:** Wi-Fi, Bluetooth, som, tela, entradas HDMI e todos os ajustes direto da tela inicial, sem voltar para a tela antiga.
- **Sua:** relógio, cores, fundos, o que aparece na tela e a disposição, tudo ajustável pelo controle.

## Imagens

| Início escuro (noite) | Central de Controle |
|---|---|
| ![Início, tema escuro](docs/mockups/02-inicio-escuro.png) | ![Central de Controle](docs/mockups/03-central-de-controle.png) |

| Prisma Max (otimização) | Fontes avaliadas |
|---|---|
| ![Prisma Max](docs/mockups/04-prisma-max.png) | ![Fontes](docs/mockups/05-fontes.png) |

*As imagens são maquetes de referência; os logos dos apps estão simplificados.*

## Duas versões

| | **Prisma** | **Prisma Max** |
|---|---|---|
| Para quem | A maioria das TVs | TVs e sticks bem fracos |
| Acesso especial | Nenhum | Acesso total pelo ADB da própria TV |
| Otimização | Pelo PC, com o [prisma-otimizador](https://github.com/lora-dev-2/prisma-otimizador) | Dentro da TV: desativa o que a marca instala de fábrica, limpa a memória, botão "desfazer tudo" |

## O que vem na Prisma

- Relógio gigante em dois estilos: **vidro fino** com borda arco-íris, ou **sólido e grosso**.
- Data, clima e previsão (Open-Meteo), "tocando agora", ícones de Wi-Fi e Bluetooth, memória livre. Cada item liga e desliga.
- **Dock de vidro** com os banners das marcas, foco no estilo Apple TV e opção de esconder apps.
- **Central de Controle** com Wi-Fi, Bluetooth, som, tela, entradas HDMI, timer, data e hora, armazenamento e "tela antiga".
- **Tema automático** (claro de dia, escuro à noite) e fundos Prisma claro e escuro, preto, branco e azul escuro.
- **Protetor de tela** personalizável.
- **Botão do controle** configurável e **timer** de desligar.
- A TV **liga direto na Prisma**, e dá para voltar para a tela antiga quando quiser.

## Documentos

- [Design](docs/design.md): o que a Prisma faz e por quê.
- [Plano da Fase 1](docs/plans/2026-11-30-prisma-fase1.md): passo a passo da construção.

## Créditos

- Ideias e trechos de referência do [Free My TV](https://github.com/simbasjungles/free-my-tv) (MIT) e do [Glass TV](https://github.com/cocombee/glass-tv) (MIT).
- Fonte [Inter](https://rsms.me/inter/), de Rasmus Andersson (SIL Open Font License 1.1).
- Dados de clima: [Open-Meteo.com](https://open-meteo.com/) (CC BY 4.0).
- Inspiração visual: tvOS e iOS da Apple. A Prisma não usa fontes, imagens nem marcas da Apple e não tem relação com a Apple.
