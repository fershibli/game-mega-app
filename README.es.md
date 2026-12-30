<div align="center">

# Mili Games

**66 juegos clásicos en una aplicación Android pequeña y privada, pensada para personas mayores.**

Cartas (13) · Juegos de mesa (15) · Rompecabezas (28) · Juegos de destreza (5) · Pasatiempos (5)

🌐 [English](README.md) · [Português](README.pt-BR.md) · **Español** · [Français](README.fr.md) · [Italiano](README.it.md) · [Deutsch](README.de.md) · [Русский](README.ru.md) · [日本語](README.ja.md) · [中文](README.zh-CN.md) · [العربية](README.ar.md)

[![CI](https://github.com/fershibli/game-mega-app/actions/workflows/ci.yml/badge.svg)](https://github.com/fershibli/game-mega-app/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/fershibli/game-mega-app?include_prereleases&sort=semver)](https://github.com/fershibli/game-mega-app/releases)
![Licencia: MIT](https://img.shields.io/badge/licencia-MIT-green)
![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-3DDC84)
![APK unos 4,5 MB](https://img.shields.io/badge/APK-~4%2C5%20MB-blue)
![Sin permisos](https://img.shields.io/badge/permisos-ninguno-brightgreen)

<img src="docs/screenshots/readme/banner.png" alt="La pantalla de inicio, una imagen por categoría">

</div>

> Esta aplicación se hizo para mi madre, a quien le encantan estos juegos. Es gratuita para todo el mundo, para siempre:
> sin anuncios, sin cuentas, sin compras, sin internet y sin recogida de datos.

## Contenido

1. [Lo más destacado](#lo-más-destacado)
2. [Los juegos](#los-juegos)
3. [Pensada para personas mayores](#pensada-para-personas-mayores)
4. [Instalación](#instalación)
5. [Por qué puedes confiar en ella](#por-qué-puedes-confiar-en-ella)
6. [Documentación](#documentación)
7. [Compilar desde el código](#compilar-desde-el-código)
8. [Hecha con ayuda de IA](#hecha-con-ayuda-de-ia)
9. [Licencia](#licencia)

## Lo más destacado

<table>
<tr>
<td width="300" valign="top"><img src="docs/screenshots/readme/tour.webp" width="280" alt="Un recorrido rápido por las categorías, hasta abrir Mascotita"></td>
<td valign="top">

- **66 juegos** en cinco categorías, la mayoría con **Fácil / Medio / Difícil**.
- **Los retos se generan al momento** (Sudoku, Mahjong, Tuberías, Une los colores, Crucigrama…), así que nunca se repiten, y todos **tienen solución garantizada**.
- **Rivales en el ordenador** en todos los juegos de cartas y de tablero con rival, o **pasa el teléfono** para jugar con otras personas.
- **Zoom con dos dedos en todos los juegos**, y zoom con un dedo en el modo una mano.
- **Guardado automático**: si la aplicación se cierra sin querer, ofrece seguir justo donde lo dejaste (activa **Abrir en el último juego** en Ajustes para verlo en cuanto se abra la aplicación).
- **10 idiomas**: inglés, portugués de Brasil, español, francés, italiano, alemán, ruso, japonés, chino simplificado y árabe, tanto la interfaz *como* los diccionarios del crucigrama.
- **Pequeña y ligera**: unos **4,5 MB**, Kotlin nativo + Jetpack Compose, sin motor de juego y sin imágenes: todo el arte se dibuja con código.

</td>
</tr>
</table>

## Los juegos

### 🃏 Cartas · 13

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/solitaire.png" width="140" alt="Solitario"><br><sub><b>Solitario</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/buraco.png" width="140" alt="Buraco (canasta)"><br><sub><b>Buraco (canasta)</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/cacheta.png" width="140" alt="Cacheta (rummy)"><br><sub><b>Cacheta (rummy)</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/truco.png" width="140" alt="Truco brasileño"><br><sub><b>Truco brasileño</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/spider.png" width="140" alt="Solitario Spider"><br><sub><b>Solitario Spider</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/freecell.png" width="140" alt="Carta blanca"><br><sub><b>Carta blanca</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pyramid.png" width="140" alt="Pirámide"><br><sub><b>Pirámide</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/sueca.png" width="140" alt="Sueca (triunfo)"><br><sub><b>Sueca (triunfo)</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/bisca.png" width="140" alt="Brisca"><br><sub><b>Brisca</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/hearts.png" width="140" alt="Corazones"><br><sub><b>Corazones</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/escova.png" width="140" alt="Escoba"><br><sub><b>Escoba</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/tranca.png" width="140" alt="Tranca (canasta)"><br><sub><b>Tranca (canasta)</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/canastra.png" width="140" alt="Canasta"><br><sub><b>Canasta</b></sub></td>
<td width="20%"></td>
<td width="20%"></td>
</tr>
</table>

### ♟️ Juegos de mesa · 15

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/backgammon.png" width="140" alt="Backgammon"><br><sub><b>Backgammon</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/reversi.png" width="140" alt="Reversi"><br><sub><b>Reversi</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/checkers.png" width="140" alt="Damas"><br><sub><b>Damas</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/chess.png" width="140" alt="Ajedrez"><br><sub><b>Ajedrez</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/xiangqi.png" width="140" alt="Ajedrez chino"><br><sub><b>Ajedrez chino</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/janggi.png" width="140" alt="Ajedrez coreano"><br><sub><b>Ajedrez coreano</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/shogi.png" width="140" alt="Shogi"><br><sub><b>Shogi</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/go.png" width="140" alt="Go"><br><sub><b>Go</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/gomoku.png" width="140" alt="Cinco en raya"><br><sub><b>Cinco en raya</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/fourinrow.png" width="140" alt="Cuatro en línea"><br><sub><b>Cuatro en línea</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/ludo.png" width="140" alt="Parchís"><br><sub><b>Parchís</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/morris.png" width="140" alt="Juego del molino"><br><sub><b>Juego del molino</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/mancala.png" width="140" alt="Mancala"><br><sub><b>Mancala</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/battleship.png" width="140" alt="Batalla naval"><br><sub><b>Batalla naval</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/domino.png" width="140" alt="Dominó"><br><sub><b>Dominó</b></sub></td>
</tr>
</table>

### 🧩 Rompecabezas · 28

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/sudoku.png" width="140" alt="Sudoku"><br><sub><b>Sudoku</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/mahjong.png" width="140" alt="Mahjong"><br><sub><b>Mahjong</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/crossword.png" width="140" alt="Crucigrama"><br><sub><b>Crucigrama</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pipes.png" width="140" alt="Tuberías"><br><sub><b>Tuberías</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/connect.png" width="140" alt="Une los colores"><br><sub><b>Une los colores</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/dots.png" width="140" alt="Puntos"><br><sub><b>Puntos</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/cube.png" width="140" alt="Cubo mágico"><br><sub><b>Cubo mágico</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/blocks.png" width="140" alt="Puzle de bloques"><br><sub><b>Puzle de bloques</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pairs.png" width="140" alt="Gotas de color"><br><sub><b>Gotas de color</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pegs.png" width="140" alt="Senku"><br><sub><b>Senku</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/memory.png" width="140" alt="Parejas"><br><sub><b>Parejas</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/sequence.png" width="140" alt="Sigue los colores"><br><sub><b>Sigue los colores</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/nonogram.png" width="140" alt="Nonograma"><br><sub><b>Nonograma</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/kakuro.png" width="140" alt="Kakuro"><br><sub><b>Kakuro</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/killer.png" width="140" alt="Sudoku de sumas"><br><sub><b>Sudoku de sumas</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/wordsearch.png" width="140" alt="Sopa de letras"><br><sub><b>Sopa de letras</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/anagram.png" width="140" alt="Anagramas"><br><sub><b>Anagramas</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/dayword.png" width="140" alt="Palabra del día"><br><sub><b>Palabra del día</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/guessword.png" width="140" alt="Adivina la palabra"><br><sub><b>Adivina la palabra</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/cryptogram.png" width="140" alt="Criptograma"><br><sub><b>Criptograma</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/maze.png" width="140" alt="Laberinto"><br><sub><b>Laberinto</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/lights.png" width="140" alt="Apaga las luces"><br><sub><b>Apaga las luces</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/boxes.png" width="140" alt="Empuja cajas"><br><sub><b>Empuja cajas</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/merge.png" width="140" alt="Une números"><br><sub><b>Une números</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/tangram.png" width="140" alt="Tangram"><br><sub><b>Tangram</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/parking.png" width="140" alt="Aparcamiento"><br><sub><b>Aparcamiento</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/bottles.png" width="140" alt="Botellas de colores"><br><sub><b>Botellas de colores</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/flags.png" width="140" alt="Banderas del mundo"><br><sub><b>Banderas del mundo</b></sub></td>
<td width="20%"></td>
<td width="20%"></td>
</tr>
</table>

### 🎯 Juegos de destreza · 5

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/snake.png" width="140" alt="Serpiente"><br><sub><b>Serpiente</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pinball.png" width="140" alt="Pinball"><br><sub><b>Pinball</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/crossing.png" width="140" alt="Cruzar caminos"><br><sub><b>Cruzar caminos</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/waterrings.png" width="140" alt="Aros en el agua"><br><sub><b>Aros en el agua</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/platforms.png" width="140" alt="Salta Gatito"><br><sub><b>Salta Gatito</b></sub></td>
</tr>
</table>

### 🌻 Pasatiempos · 5

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pet.png" width="140" alt="Mascotita"><br><sub><b>Mascotita</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/farm.png" width="140" alt="Granja"><br><sub><b>Granja</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/trail.png" width="140" alt="Camino de la vida"><br><sub><b>Camino de la vida</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/journey.png" width="140" alt="Travesía"><br><sub><b>Travesía</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/aquarium.png" width="140" alt="Acuario"><br><sub><b>Acuario</b></sub></td>
</tr>
</table>

Reglas completas y consejos: **[Guía de uso](docs/es/user-guide.md)**.

## Pensada para personas mayores

- **Navegación muy sencilla**: elige el juego (solo imágenes, no hace falta leer) → su página, con todas las preguntas a la vez (quién juega, la dificultad…) y tus últimas respuestas ya elegidas → **Jugar**. El engranaje (⚙) siempre está en la misma esquina.
- **Botones al alcance del pulgar**: casi todos los botones de acción están en la mitad inferior de la pantalla. El **modo zurdo** los refleja.
- **Modo una mano**: el engranaje se convierte en una burbuja flotante que se esconde en el borde; el zoom funciona con **doble toque** o **mantener y girar**.
- **Tamaño de texto y de piezas/botones ajustable** (del 80 % al 160 %).
- **Tres modos de color, cada uno con su modo oscuro**: Normal (contraste medio), Alto contraste (bordes gruesos) y Para daltonismo (paleta Okabe–Ito, formas dibujadas en las piezas de color, baraja de cuatro colores).
- Zonas táctiles grandes (56 dp), letra grande, pistas y deshacer ilimitado, y ningún cronómetro.

Más: **[Sección de accesibilidad de la guía](docs/es/user-guide.md#accesibilidad)**.

| Inicio (oscuro) | Alto contraste | Daltonismo + oscuro | Modo una mano |
|---|---|---|---|
| <img src="docs/screenshots/home_dark.png" width="180"> | <img src="docs/screenshots/home_high_contrast.png" width="180"> | <img src="docs/screenshots/home_colorblind_dark.png" width="180"> | <img src="docs/screenshots/home_one_hand.png" width="180"> |

| Dificultad | Ajustes | ¿Continuar? | Conectar (daltonismo) |
|---|---|---|---|
| <img src="docs/screenshots/start_mahjong.png" width="180"> | <img src="docs/screenshots/settings.png" width="180"> | <img src="docs/screenshots/resume_dialog.png" width="180"> | <img src="docs/screenshots/game_connect_colorblind.png" width="180"> |

Todas las capturas se generan automáticamente desde el código real (ver [Compilar](docs/es/building.md#capturas)).

## Instalación

1. En el teléfono Android, abre **[Releases](https://github.com/fershibli/game-mega-app/releases)** y descarga el `MiliGames-vX.Y.Z.apk` más reciente.
2. Abre el archivo. Si Android lo pide, permite que el navegador o el gestor de archivos "instale aplicaciones desconocidas".
3. Opcional: compara el SHA-256 del archivo con el `SHA256SUMS.txt` de la misma versión.

Necesita Android 7.0 o posterior. Paso a paso: [Guía → Instalación](docs/es/user-guide.md#instalación).

## Por qué puedes confiar en ella

| Afirmación | Cómo comprobarlo tú mismo |
|---|---|
| Sin internet ni rastreo | El manifiesto **no declara ningún permiso** ([AndroidManifest.xml](app/src/main/AndroidManifest.xml)); sin `INTERNET`, Android bloquea cualquier conexión. |
| Sin código oculto | 100 % código abierto; solo bibliotecas oficiales AndroidX/Kotlin ([libs.versions.toml](gradle/libs.versions.toml)). Ningún SDK de publicidad ni de analítica. |
| Lo que compila el CI es lo que instalas | Cada push se compila, se prueba y se analiza en GitHub Actions; los APK se publican con sumas SHA-256. El bloque de "información de dependencias" de Google está desactivado, así que todo el contenido del APK se puede inspeccionar. |
| Funciona | Más de 1.600 pruebas automáticas en cada compilación: reglas, generadores (todo reto tiene solución), IA, traducciones, guardado automático y el flujo de la interfaz (zoom, una mano, navegación). Lint trata las advertencias como errores. |
| Herramientas de compilación seguras | El checksum del Gradle wrapper está fijado y se valida en el CI; Dependabot mantiene las dependencias al día. |

Detalles: **[Confianza, privacidad y seguridad](docs/es/trust.md)** · [SECURITY.md](SECURITY.md)

## Documentación

| Idioma | Guía de uso | Confianza y privacidad | Diseño técnico | Compilar y contribuir |
|---|---|---|---|---|
| English | [user-guide](docs/en/user-guide.md) | [trust](docs/en/trust.md) | [technical](docs/en/technical.md) | [building](docs/en/building.md) |
| Português | [guia](docs/pt-BR/user-guide.md) | [confiança](docs/pt-BR/trust.md) | [técnico](docs/pt-BR/technical.md) | [compilar](docs/pt-BR/building.md) |
| Español | [guía](docs/es/user-guide.md) | [confianza](docs/es/trust.md) | [técnico](docs/es/technical.md) | [compilar](docs/es/building.md) |
| Français | [guide](docs/fr/user-guide.md) | [confiance](docs/fr/trust.md) | [technique](docs/fr/technical.md) | [compiler](docs/fr/building.md) |
| Italiano | [guida](docs/it/user-guide.md) | [fiducia](docs/it/trust.md) | [tecnico](docs/it/technical.md) | [building (EN)](docs/en/building.md) |
| Deutsch | [Anleitung](docs/de/user-guide.md) | [Vertrauen](docs/de/trust.md) | [Technik](docs/de/technical.md) | [building (EN)](docs/en/building.md) |
| Русский | [руководство](docs/ru/user-guide.md) | [доверие](docs/ru/trust.md) | [техническое](docs/ru/technical.md) | [building (EN)](docs/en/building.md) |
| 日本語 | [使い方](docs/ja/user-guide.md) | [信頼](docs/ja/trust.md) | [技術設計](docs/ja/technical.md) | [building (EN)](docs/en/building.md) |
| 中文 | [用户指南](docs/zh-CN/user-guide.md) | [信任与隐私](docs/zh-CN/trust.md) | [技术设计](docs/zh-CN/technical.md) | [构建与贡献](docs/zh-CN/building.md) |
| العربية | [دليل الاستخدام](docs/ar/user-guide.md) | [الثقة والخصوصية](docs/ar/trust.md) | [التصميم التقني](docs/ar/technical.md) | [building (EN)](docs/en/building.md) |

Índice completo: [docs/README.md](docs/README.md).

## Compilar desde el código

```bash
git clone https://github.com/fershibli/game-mega-app.git
cd game-mega-app
./gradlew testDebugUnitTest lintDebug assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Necesita JDK 17+ y el Android SDK (API 37). Ver [docs/es/building.md](docs/es/building.md).

## Hecha con ayuda de IA

Todo lo que hay en este repositorio —el código, el arte (cada carta, ficha, tablero e icono está dibujado con código) y esta documentación en diez idiomas— se creó con la ayuda de **Claude**, el asistente de IA de **Anthropic**, bajo la dirección del responsable del proyecto. Las decisiones de diseño se explican en [docs/es/technical.md](docs/es/technical.md), y las pruebas existen para que nadie tenga que fiarse del código a ciegas.

## Licencia

[MIT](LICENSE): libre para usar, copiar, modificar y compartir.
