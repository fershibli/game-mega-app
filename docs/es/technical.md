# Diseño técnico

🌐 [English](../en/technical.md) · [Português](../pt-BR/technical.md) · **Español** · [Français](../fr/technical.md) · [Italiano](../it/technical.md) · [Deutsch](../de/technical.md) · [Русский](../ru/technical.md) · [日本語](../ja/technical.md) · [中文](../zh-CN/technical.md) · [العربية](../ar/technical.md)

## Contenido

1. [Elección de la tecnología](#elección-de-la-tecnología)
2. [Arquitectura](#arquitectura)
3. [Estructura del proyecto](#estructura-del-proyecto)
4. [Navegación, configuración inicial y ajustes](#navegación-configuración-inicial-y-ajustes)
5. [Guardado: partidas sin terminar y mundos duraderos](#guardado-partidas-sin-terminar-y-mundos-duraderos)
6. [Tiempo de espera, animaciones y vibración](#tiempo-de-espera-animaciones-y-vibración)
7. [Zoom y gestos de una mano](#zoom-y-gestos-de-una-mano)
8. [Arte sin imágenes](#arte-sin-imágenes)
9. [Aprende a jugar y las lecciones](#aprende-a-jugar-y-las-lecciones)
10. [Por turnos en un solo teléfono](#por-turnos-en-un-solo-teléfono)
11. [Generadores de retos](#generadores-de-retos)
12. [Rivales del ordenador](#rivales-del-ordenador)
13. [Internacionalización](#internacionalización)
14. [Pruebas](#pruebas)

## Elección de la tecnología

La petición fue "React Native si es posible, pero elige lo más ligero en tamaño, RAM y procesador; solo Android". Se compararon las opciones:

| | React Native (Hermes) | Flutter | **Kotlin + Jetpack Compose** |
|---|---|---|---|
| APK final de esta aplicación | ~15–25 MB (motor JS + núcleo RN por ABI) | ~8–12 MB (motor por ABI) | **~4,5 MB** con los 57 juegos (medido) |
| Entorno extra en memoria | motor JS + puente | VM de Dart + Skia/Impeller | ninguno (se ejecuta en ART) |
| Dibujar tableros / zoom con dos dedos | requiere bibliotecas extra (Skia, gesture handler, reanimated) | incluido | incluido (`Canvas`, entrada táctil) |
| Accesibilidad nativa de Android (TalkBack, tamaño de letra) | a través de un puente | implementación propia | directa |

*Los tamaños de React Native y Flutter son cifras típicas de aplicaciones pequeñas; solo se midió el tamaño con Compose en este proyecto. La primera versión, con 11 juegos, ocupaba unos 1,3 MB.*

**Decisión:** **Kotlin + Jetpack Compose** nativo, una sola activity, sin motor de juego y sin imágenes. Compose forma parte de las bibliotecas de la plataforma Android (AndroidX), así que el APK solo contiene lo que realmente se usa tras la reducción de R8.

Otras decisiones que mantienen la aplicación pequeña y auditable:

- Sin biblioteca de navegación: la navegación es una pequeña interfaz sellada (`Screen`).
- Sin DataStore/Room: los ajustes y las elecciones recordadas usan `SharedPreferences`; cada partida sin terminar y cada mundo duradero es un archivo JSON escrito de forma atómica.
- Sin fuentes de iconos ni imágenes: los iconos y todo el arte de los juegos se dibujan con `DrawScope`, incluidas las escenas de pixel art.
- Sin permisos y sin internet: la aplicación no puede enviar nada a ninguna parte.
- Android mínimo 7.0 (API 24), para funcionar en los teléfonos antiguos que a menudo heredan las personas mayores.

## Arquitectura

```
MainActivity
 └─ MegaGamesApp (state machine, see "Navigation")
     ├─ MegaGamesTheme ── palette (6 variants), language, text and piece size, settings as CompositionLocals
     ├─ SetupScreen (first run) / HomeScreen / SettingsScreen
     ├─ IntroScreen → VariantScreen → ModeScreen → DifficultyScreen → TableScreen
     ├─ HowToScreen (Learn to play page) / TutorialScreen (lesson on the game's own board)
     └─ GameScreen ── TopBar + gear, in-game settings, "continue?", restart and end-of-game dialogs
          └─ GameContent(game) ── one composable per game
               └─ LoadGame(host, serializer, create)   ← restores or generates the state, autosaves every change
                    └─ GameLayout(status, ZoomableBoard(board), controls)
```

Cada juego se divide en:

- un **motor** (`<Game>Engine.kt`): Kotlin puro, sin dependencias de Android, estado inmutable `@Serializable`, determinista y totalmente cubierto por pruebas unitarias;
- una **pantalla** (`<Game>Game.kt`): interfaz Compose que dibuja el estado en un `Canvas` y convierte los toques en llamadas al motor;
- a menudo, su **arte** (`<Game>Art.kt`): el código de dibujo, separado de la pantalla.

Los rivales del ordenador y los generadores pesados se ejecutan en `Dispatchers.Default` para que la pantalla nunca se congele, y el ordenador muestra sus jugadas paso a paso.

## Estructura del proyecto

```
app/src/main/java/io/github/fershibli/megagames/
├── MainActivity.kt
├── core/
│   ├── Model.kt          GameId (every game, its category, variants, tables, levels), Difficulty, PlaySetup
│   ├── Settings.kt       Settings, SettingsStore, ChoiceStore (remembered choices, home order), AppLanguage
│   ├── SaveStore.kt      SavedGame, SaveStore (one game in progress per game), GameHost
│   ├── WorldStore.kt     lasting state of the pastimes and the best scores
│   ├── Tutorial.kt       the lesson model;  HowTo.kt  the Learn to play pages
│   └── GameLanguages.kt  games that cannot be played in every language
├── ui/
│   ├── MegaGamesApp.kt   navigation
│   ├── theme/            Palette.kt (6 palettes), Theme.kt, Pacing.kt (waits and animations), Haptics.kt
│   ├── components/       buttons, top bar, gear, ZoomableBoard, zoom hint, GameLayout, Handoff, TutorialGuide, Markdown
│   ├── art/              cards, suits, mahjong tiles, 3D blocks, glossy discs, PixelArt.kt, home thumbnails
│   └── screens/          Setup, Home, Intro, Variant, Mode, Difficulty, Table, HowTo, Tutorial, Settings, Game
└── games/
    ├── GameContent.kt    GameId → screen;  Tutorials.kt  GameId → lesson
    ├── <game>/           one folder per game (57)
    └── cards/ tricks/ words/ numbers/ arcade/ eastern/   pieces shared by several games
app/src/main/assets/
├── crossword/   <lang>.txt for the 10 languages   (ANSWER|clue|level)
├── cryptogram/  <lang>.txt for the 8 languages with an alphabet
└── chess/       famous.pgn   (the famous games replayed in Chess)
app/src/main/res/values*/        strings in 10 languages
docs/<lang>/games/<game>.md       the Learn to play pages (copied into the app at build time)
app/src/test/                     unit, UI-flow, translation, screenshot and benchmark tests
```

Piezas compartidas: `cards/` (baraja, dibujo de las cartas, asientos alrededor de una mesa, ayudas para los solitarios), `tricks/` (juegos de bazas: Sueca, Bisca, Corazones), `words/` (`WordKit`: diccionarios y teclados de los juegos de palabras), `numbers/` (teclado numérico y la lógica de sumas del Kakuro y del Sudoku de sumas), `arcade/` (inicio y pausa de los juegos en movimiento, y la mejor puntuación de cada nivel) y `eastern/` (un solo motor para el Ajedrez chino, el Ajedrez coreano y el Shogi).

## Navegación, configuración inicial y ajustes

- La **navegación** es una `sealed interface Screen`. Del menú a un juego hay una sola página, `Start` (`StartScreen`): Aprende a jugar y todas las preguntas que tiene el juego (las reglas, con el ordenador o por turnos, la dificultad, cuántos en la mesa, la duración de la serie y el límite de tiempo), cada una como una fila de opciones grandes con las últimas respuestas elegidas (`ChoiceStore`, que también guarda el nivel de cada juego), así que **Jugar** inicia el juego. Un juego solo muestra las preguntas que tiene. El botón Atrás del teléfono vuelve a la lista y, dentro de un juego, abre/cierra los ajustes de la partida, así que nunca se abandona un juego sin querer.
- **Configuración inicial**: en una instalación nueva, `SetupScreen` hace unas pocas preguntas, una por pantalla (tamaño del texto, mano, cómo se listan los juegos, claro u oscuro, dificultad). Cada respuesta se guarda al momento como un ajuste. `skipSetupForExistingUser` se ejecuta una sola vez: quien actualiza desde una versión sin la configuración inicial (con un ajuste guardado, una partida sin terminar o un mundo ya en el teléfono) nunca la ve.
- Los **ajustes** son una `data class` inmutable que se guarda en `SharedPreferences` en cada cambio y se entrega a toda la interfaz mediante `CompositionLocal`s. Los valores desconocidos vuelven al valor predeterminado, así que los archivos de ajustes antiguos se siguen cargando.
- Las **elecciones recordadas** (`ChoiceStore`) no son ajustes: las reglas, la forma de jugar, los asientos, la duración de la serie y el límite de tiempo elegidos la última vez en cada juego (ya seleccionados, para que un toque inicie el juego), el idioma elegido para un juego que no está disponible en el idioma de la aplicación, cuántas veces se mostró cada aviso de zoom y el orden de la pantalla de inicio ("Últimos jugados primero", guardado tanto para la lista por grupos como para la lista única).
- **Series y reloj**: `PlaySetup` lleva `bestOf` (1, 3 o 5) en los juegos contra el ordenador, con las victorias y derrotas hasta el momento, y `minutes` (0, 5, 10, 20 o 30) en los juegos con niveles que se juegan en solitario. `GameHost.ready` indica cuándo un juego está construido y en pantalla: el reloj solo arranca entonces, porque construir un reto grande puede tardar un momento.
- La activity gestiona ella misma los cambios de configuración (`android:configChanges`), así que girar, plegar el dispositivo o cambiar el modo oscuro nunca recrea la pantalla ni pierde el estado.

## Guardado: partidas sin terminar y mundos duraderos

- **Una partida sin terminar por juego** (`SaveStore`): cada juego se guarda en `files/saves/<key>.json`, así que dejar un sudoku por un solitario no pierde nada. Un guardado contiene la clave del juego, el nivel, las reglas, el `PlaySetup`, el idioma de un juego fijado a uno, los segundos que quedan en el reloj y el estado propio del juego en JSON. Un pequeño archivo `last` indica qué juego se guardó por último.
- **Guardado automático**: `LoadGame` envuelve el estado de un juego en un `MutableState` y lo observa con `snapshotFlow`; cada estado nuevo pasa por `GameHost.save` hasta `SaveStore`, que escribe en un único hilo en segundo plano, *gana la escritura más reciente* (una escritura más antigua que aún espera en la cola cede su lugar), mediante un archivo temporal + renombrado, así que un cierre inesperado nunca deja medio archivo. `GameHost.finish()` borra el guardado, de modo que las partidas terminadas no se vuelven a ofrecer; `GameHost.discard()` lo borra definitivamente, y ninguna jugada tardía ni ningún tic del reloj puede recuperarlo.
- **Guardados antiguos**: el JSON se lee con `ignoreUnknownKeys`, los campos nuevos siempre tienen valores predeterminados y las claves guardadas (`GameId.key`, nombres de enum, claves de variantes) nunca cambian. Hasta la versión 2.0 la aplicación guardaba un único `current_game.json`; en el primer arranque de una versión más nueva pasa a ser el guardado de ese juego. Un guardado que no se puede decodificar se ignora y se genera una partida nueva.
- **"¿Continuar?"**: en un arranque en frío, solo si el ajuste `openLastGame` está activado (desactivado por defecto), `MegaGamesApp` abre el último juego guardado con la pregunta; si no, abre la pantalla de inicio, donde cada juego con un guardado lleva una marca ▶ y pregunta "¿seguir jugando o nuevo juego?".
- **Mundos duraderos** (`WorldStore`, `files/worlds/<key>.json`): la Mascotita, la Granja y la Travesía guardan su mundo aparte de las partidas sin terminar, así que un sudoku nuevo nunca borra la mascota, y varios otros juegos (Serpiente, Puzle de bloques, Une números, Parejas…) también guardan allí su mejor puntuación por nivel. El mundo de la Granja lleva una `version` y `FarmRules.migrate` pone al día las granjas antiguas.
- Un guardado son unos pocos kilobytes de texto (`SaveSizeTest`).

## Tiempo de espera, animaciones y vibración

- El **Tiempo de espera** (`Pace`: Rápido ×0,6, Normal ×1, Tranquilo ×2) escala todas las pausas: los turnos del ordenador, la pausa antes de que aparezcan las cosas del siguiente jugador, cuánto tiempo se queda un mensaje. El código nunca llama a un `delay` fijo; lee `currentPace` en la composición y llama a `pace.wait(ms)` en los efectos.
- Las **Animaciones** (`Motion`: Desactivadas, Suaves, Completas) escalan todos los movimientos: `motion.spec(ms)` da un `snap()` instantáneo cuando las animaciones están desactivadas y una transición más lenta cuando son suaves; `motion.swing(x)` reduce los rebotes y las sacudidas.
- La **Vibración** (`Haptics`) tiene tres grupos que se pueden desactivar por separado (jugadas en un tablero, botones, fin de un juego). Usa la respuesta háptica de la vista, que no necesita ningún permiso y sigue el ajuste "vibrar al tocar" del propio teléfono.

## Zoom y gestos de una mano

`ZoomableBoard` envuelve todos los tableros. Escucha en la pasada **Initial** de los eventos táctiles, antes de que el juego los vea:

- Dos o más dedos (con el *zoom con dos dedos* activado) → zoom alrededor del centro de los dedos y desplazamiento, hasta 4×; esos eventos se consumen para que el juego nunca reciba un toque suelto.
- Un dedo → pasa sin cambios; los juegos usan coordenadas locales normales porque el tablero se transforma con `graphicsLayer` (Compose convierte las coordenadas del toque automáticamente).
- Una mano, *doble toque*: el segundo toque de un doble toque se consume; toque = paso de zoom (1× → 2× → 3× → 1×), tocar y arrastrar = desplazar.
- Una mano, *mantener y girar*: tras el tiempo de pulsación larga (con vibración), el ángulo del dedo alrededor del punto pulsado controla un zoom exponencial (horario = acercar). El doble toque vuelve a lo normal y doble toque y arrastrar desplaza.
- **Desplazamiento con un dedo** (`OneFingerPan`): los juegos que se juegan solo con toques (Kakuro, Sudoku de sumas, Mahjong) dejan que un dedo mueva el tablero ampliado; el Nonograma, donde arrastrar pinta, solo mueve el tablero con un arrastre que empieza fuera de su zona de juego.
- **Abrir ya ampliado**: con el *tamaño de piezas y botones* por encima del 100 %, esos cuatro juegos se abren ya ampliados, mirando el mejor lugar para empezar (`ZoomAnchor`). Las 3 primeras veces que cada uno lo hace, `ZoomHint` oscurece el tablero y una manita muestra el arrastre que lo mueve.

El desplazamiento está limitado para que el tablero nunca salga de la pantalla, y aparece un botón para restablecer mientras hay zoom.

## Arte sin imágenes

Todo el arte se dibuja al momento con `DrawScope` de Compose, así que es nítido con cualquier zoom y cambia de color solo en cada una de las seis paletas:

- **Profundidad**: `raisedBlock()` dibuja capas laterales apiladas de claro a oscuro y una cara con degradado (fichas de mahjong, dados); `glossyDisc()` dibuja sombra, degradado radial, un reborde y un brillo (fichas de damas, discos de reversi, puntos); las cartas llevan una sombra suave en varias capas.
- **Cartas**: los palos son trazados vectoriales; los valores aparecen grandes en las dos esquinas superiores para que se lean aunque las cartas se solapen; las figuras llevan una corona; la paleta para daltonismo usa una baraja de cuatro colores; el francés usa R/D/V para Rey/Dama/Sota.
- **Mahjong**: círculos, bambúes (con el pájaro tradicional en el 1), caracteres (numerales chinos + 萬), vientos, dragones, flores y estaciones, más un índice occidental en la esquina.
- **Pixel art** (`ui/art/PixelArt.kt`): la Granja, el Camino de la vida, el Aparcamiento, la Travesía, la Mascotita y la mesa del Pinball son pequeños dibujos escritos en el código como filas de caracteres, empaquetados en un `IntArray` de tramos (columna, fila, longitud, color) y dibujados en píxeles enteros. Una cuadrícula isométrica 2:1 coloca las casillas de la granja, y `PixelColors` adapta a cada paleta los colores acogedores compartidos.
- **Miniaturas de inicio**: el dibujo de cada juego en la pantalla de inicio lo hace `Thumbnails.kt`, con un nombre hablado para TalkBack.
- **Paletas**: Normal, Alto contraste y Para daltonismo (Okabe–Ito), cada una clara y oscura. En las paletas accesibles, cada pieza de color lleva además una forma (`drawSymbol`).

## Aprende a jugar y las lecciones

- **Aprende a jugar** muestra la página del juego de la documentación: la tarea de Gradle `HowToPages` copia `docs/<lang>/games/<game>.md` en los assets de la aplicación, así que la página de la aplicación y la de GitHub son el mismo archivo. `HowTo.clean` deja fuera la barra de idiomas, las imágenes y los envoltorios HTML, y `Markdown.kt` dibuja el pequeño subconjunto que usan las páginas (títulos, párrafos, listas, tablas, negrita). Un idioma sin la página vuelve al inglés.
- **Lecciones** (`Tutorial`): una posición preparada para la lección más unos pocos pasos, cada uno diciendo una cosa sobre un lugar del tablero. Un paso es `READ` (solo lo señala), `SHOW` (una mano hace la jugada) o `TRY` (solo ese lugar responde al toque). El juego le dice a la lección dónde están sus lugares y cómo jugarlos a través de `TutorialGuide`, así que la lección se desarrolla en la propia pantalla del juego. Juegos con lección: Solitario, Sudoku, Buraco, Mahjong y la Travesía (`games/Tutorials.kt`); cada juego nuevo llega con una.

## Por turnos en un solo teléfono

- Un juego con `takeTurns` añade "Por turnos en este teléfono" a la pantalla de modo; `tables` enumera los asientos con los que se puede jugar (`TableSize`, con un número de equipos, para que los mismos 4 o 6 asientos se puedan ofrecer por parejas, por tríos o cada uno por su cuenta).
- `Handoff` cubre la pantalla entre turnos. Mientras su fase no es `PLAYING`, el juego oculta todo lo que es privado de un jugador (cartas en la mano, barcos, un atril). La cubierta muestra quién juega a continuación; un toque oscurece la escena, cambia al lado de la mesa de ese jugador, espera (según el tiempo de espera) y luego muestra sus cosas. El tablero nunca gira.
- Un juego entre personas termina con `GameOutcome(shared = true)`: nadie le ganó al teléfono, así que el final dice "Fin de la partida" y quién ganó.

## Generadores de retos

| Juego | Método | Garantía (probada) |
|---|---|---|
| Sudoku | Cuadrícula completa aleatoria por vuelta atrás; quita números en orden aleatorio y mantiene cada eliminación solo si un contador de soluciones (vuelta atrás por la casilla más restringida, se detiene en 2) sigue encontrando exactamente una solución. | Solución única; número de pistas por nivel |
| Sudoku de sumas | Un sudoku completo aleatorio, jaulas aleatorias que crecen casilla a casilla; un resolvedor que razona como una persona (con las técnicas del nivel) divide la jaula donde se atasca y vuelve a intentarlo. | Se resuelve solo con lógica, así que tiene exactamente una solución |
| Kakuro | Un diseño simétrico aleatorio con tramos de 2 hasta el máximo del nivel, un relleno aleatorio (vuelta atrás) y las sumas leídas de él; mientras la lógica no pueda decidir todas las casillas, se cambia una cifra sin decidir. | Se resuelve solo con lógica, así que tiene exactamente una solución |
| Nonograma | Dibujos hechos a mano (o un patrón simétrico aleatorio), conservados solo cuando mirar una línea a la vez siempre basta para encontrar otra casilla. | Dibujo único, nunca hace falta adivinar |
| Mahjong | Diseños fijos (torre 48, fortaleza 96, tortuga 144 puesta de pie). Las caras se reparten *simulando la partida al revés*: se quitan una y otra vez dos posiciones libres en ese momento y reciben una pareja igual. Mezclar repite el proceso con las fichas que quedan. | Todo reparto y toda mezcla tienen solución |
| Celdas libres | Repartos aleatorios comprobados por un resolvedor de "mejor primero": Fácil se gana con dos celdas libres, Medio necesita tres y Difícil las cuatro. El mismo resolvedor da las pistas. | Todo reparto se puede ganar |
| Empuja cajas | Las cajas empiezan en sus marcas y se alejan con movimientos aleatorios hacia atrás; un resolvedor en anchura encuentra el menor número de empujes. | Toda habitación tiene solución |
| Aparcamiento | Vehículos aleatorios alrededor del coche rojo; de todas las disposiciones que pueden alcanzar, el inicio es una cuyo menor número de movimientos para salir cae en el rango del nivel. | Tiene solución, con un menor número de movimientos conocido |
| Botellas de colores | Los colores del nivel se barajan en botellas llenas, más dos vacías; un solucionador en profundidad (que recuerda los estados del estante) solo acepta estantes que puede ordenar y rechaza botellas que empiezan con un solo color o una racha larga. El mismo solucionador da las pistas. Después, un jugador que vierte sin pensar por adelantado juega el estante 16 veces, siempre con las mismas semillas: Fácil se queda con estantes que ese jugador gana de 7 a 12 veces, Medio de 2 a 6 y Difícil como mucho una, así que cada nivel pide más planificación. Las botellas más altas (medianas, y tubos altos de hasta 12 capas) usan menos colores para que la búsqueda siga siendo rápida. | Todo estante tiene solución |
| Apaga las luces | Toques aleatorios a partir de un tablero apagado; el resolvedor trata la cuadrícula como un sistema de ecuaciones (eliminación de Gauss). | Tiene solución; la pista sigue la solución más corta |
| Laberinto | Un laberinto perfecto excavado por un recorrido en profundidad (vuelta atrás recursiva). | Todas las casillas son alcanzables; un solo camino hasta la casa |
| Tuberías | Árbol generador aleatorio que crece desde la fuente central (Prim aleatorio, evitando cruces de 4 salidas) y luego cada pieza girada al azar. | Conectado, sin circuitos, con solución; nunca empieza resuelto |
| Une los colores | Un camino hamiltoniano (serpentina) aleatorizado con miles de movimientos "backbite" y luego cortado en tramos de colores de 3 o más casillas cuyos extremos no se tocan. | Tiene solución con el tablero entero lleno |
| Crucigrama | Palabras que se ajustan al nivel y que no se usaron en las últimas partidas (primero una palabra larga al azar, luego un orden casi aleatorio), colocadas solo donde cruzan letras existentes, sin rozar de lado otras palabras; la mejor de hasta 60 intentos; numeradas como en un crucigrama impreso. | Sin choques de letras; número de palabras por nivel |
| Puntos | Colores aleatorios; reposición tras la gravedad; el tablero se baraja si no hay jugada. | Siempre hay una jugada |
| Juegos de cartas | Barajado justo de una o dos barajas (`kotlin.random`). | — |

## Rivales del ordenador

Tal como se pidió, primero se consideró un motor ya hecho:

- **GNU Backgammon** es el motor de backgammon de código abierto de referencia, pero está escrito en C bajo GPL y habría que compilarlo con el NDK para cada tipo de procesador, lo que añadiría megas y obligaría a toda la aplicación a usar la GPL.
- Para el **Buraco** no existe ningún motor de código abierto consolidado (solo proyectos personales y debates en foros).

Por eso los rivales se escribieron específicamente para esta aplicación, en Kotlin puro. **El ordenador nunca mira la información oculta**: en los juegos de cartas solo ve su propia mano y lo que se jugó en la mesa, y cuando necesita adivinar imagina repartos posibles de las cartas que no ha visto.

**Reversi**: minimax con poda alfa-beta. Evaluación: tabla de pesos por posición (esquinas +100, casillas junto a las esquinas −20/−50), movilidad y recuento de fichas al final. Fácil: profundidad 1 con un 35 % de jugadas al azar. Medio: profundidad 3 (8 en el final). Difícil: profundidad 6 y búsqueda completa de las 12 últimas casillas vacías (final perfecto).

**Backgammon**: generación completa de jugadas (entrar desde la barra, capturar, sacar fichas con la regla del dado mayor, regla de "usar los dos dados / el mayor") sobre una vista relativa a cada jugador. Evaluación: diferencia en el recuento de puntos (pips), puntos hechos ponderados por su importancia, longitud del bloqueo, anclas, exposición de las fichas solas estimada por cuántas de las 36 tiradas las alcanzan, fichas en la barra y una evaluación de carrera aparte cuando ya no hay contacto. Fácil: juega al azar el 45 % de las veces. Medio: la mejor evaluación tras su propia jugada. Difícil: toma los 5 mejores candidatos y mira una tirada por delante, promediando la mejor respuesta del rival en las 21 tiradas posibles (expectimax).

**Buraco**: jugador heurístico: decide si toma el pozo (carta superior utilizable al momento, valor de todo el pozo), baja primero las escaleras naturales, añade cartas a las escaleras existentes, usa los comodines según el nivel (el Difícil mantiene limpias las canastas limpias) y descarta la carta con menor "valor de conservar" (vecinas en la mano, encaje con sus escaleras) más un "coste de peligro" para las cartas que alargarían tus escaleras o coinciden con cartas que has recogido.

Los demás rivales, en resumen:

| Juegos | Método |
|---|---|
| Ajedrez; Ajedrez chino, Ajedrez coreano, Shogi (`eastern/`) | Alfa-beta (negamax) con profundización iterativa dentro de un presupuesto de tiempo, capturas primero (víctima más valiosa, atacante menos valioso), jugadas killer y una búsqueda de quiescencia sobre las capturas. Fácil mira una jugada por delante con ruido; Medio, unas pocas jugadas; Difícil, tan hondo como permita el tiempo. |
| Damas, Juego del molino, Mancala, Cuatro en línea | Negamax con alfa-beta y profundización iterativa; Cuatro en línea usa bitboards y una tabla de transposición. |
| Cinco en raya | Cada ventana de cinco casillas se puntúa de forma incremental; los cuatros siempre se completan o se bloquean; Medio y Difícil buscan con alfa-beta entre las casillas más prometedoras, y Difícil también busca una victoria mediante una serie de cuatros. |
| Go | Fácil juega casi al azar pero captura las piedras en atari; Medio y Difícil ejecutan una búsqueda de árbol Monte Carlo ligera (UCT) dentro de un presupuesto de tiempo. Ningún nivel rellena sus propios ojos. |
| Parchís | Todos los niveles hacen una jugada ganadora si la hay; después, Fácil juega al azar, Medio de forma voraz y Difícil mira una tirada por delante (expectimax). |
| Truco | Imagina muchos repartos de las cartas no vistas, los juega hasta el final con una política sensata y cuenta su "probabilidad de ganar"; a partir de ella pide truco, acepta, sube y a veces farolea. |
| Sueca, Bisca, Corazones, Escoba, Cacheta | Sentido de las cartas escrito a mano (llevarse puntos barato, cargar la baza segura de un compañero, guardar triunfos y ases); en Difícil, la Sueca y la Bisca también prueban cada carta contra repartos imaginados. |
| Batalla naval | Fácil acierta los barcos solo por casualidad; Medio busca al azar y luego termina un barco que ha tocado; Difícil además apunta donde mejor caben los barcos que siguen a flote. |

### Benchmarks

Ordenador contra ordenador, generado por `AiBenchmarkTest` (opcional):

| Juego | Difícil vs Fácil | Medio vs Fácil | Difícil vs Medio |
|---|---|---|---|
| Buraco (100 partidas) | 92 % de victorias, +903 pts de media | 92 %, +925 pts | 52 %, +77 pts |
| Backgammon (60 partidas) | 98 % | 100 % | 48 % |
| Reversi (20 partidas) | 100 % | 95 % | 95 % |

Medio y Difícil quedan cerca cuando dos ordenadores juegan al Backgammon o al Buraco; ambos son mucho más fuertes que Fácil. Contra personas, el conocimiento extra del Difícil (mirar por delante en Backgammon, memoria de lo que recoges y descartes defensivos en Buraco) pesa más que contra otro programa. `EasternBenchmarkTest` hace lo mismo con el Ajedrez chino, el Ajedrez coreano y el Shogi.

## Internacionalización

- **10 idiomas**: los textos de la interfaz están en `res/values/strings.xml` (inglés) y en `values-pt`, `values-es`, `values-fr`, `values-it`, `values-de`, `values-ru`, `values-ja`, `values-zh` y `values-ar`. Lint falla si falta una traducción, y `TranslationsTest` comprueba los marcadores.
- El cambio de idioma dentro de la aplicación envuelve el árbol de Compose en un contexto creado con `createConfigurationContext`, así que funciona en todas las versiones de Android sin AppCompat. En Android 13+ los idiomas también aparecen en los ajustes de idioma por aplicación del sistema (`locales_config.xml`).
- Solo se empaquetan estos diez idiomas (`localeFilters`), y la división por idioma está desactivada en los app bundles, así que cambiar de idioma nunca necesita descargas.
- El **árabe** se lee de derecha a izquierda: las pantallas se reflejan, mientras que los tableros de los juegos mantienen su propia disposición. Una fila con lados físicos (las paletas del Pinball) se fuerza de izquierda a derecha.
- **Juegos limitados a algunos idiomas**: un juego enumera sus `languages` (el Criptograma necesita un alfabeto, así que no tiene chino ni japonés). Sigue apareciendo en la pantalla de inicio; en otro idioma, `GameLanguages` pregunta en qué idioma jugar, recuerda la elección y fija a ella la partida guardada.
- Los **juegos de palabras** comparten `WordKit`: diccionarios en `assets/crossword/<lang>.txt` (`ANSWER|clue|level`, más de mil palabras por idioma, comprobados por `scripts/check_dictionary.py` y `DictionarySizeTest`) y los teclados (QWERTY, español con Ñ, AZERTY, QWERTZ, ЙЦУКЕН). Las respuestas se normalizan (mayúsculas, sin tildes, Ñ conservada en español y Й en ruso, Œ → OE, Ä Ö Ü ß del alemán → AE OE UE SS, Ё del ruso → Е; el japonés pasa a katakana, con los kana pequeños en tamaño normal); el árabe quita los harakat y escribe أ إ آ como ا, y su cuadrícula se muestra reflejada para que las palabras horizontales se lean de derecha a izquierda; en chino y japonés, cada carácter es una casilla y las letras se eligen de un banco.

## Pruebas

Más de 1200 pruebas en unas 130 clases de prueba, que se ejecutan en cada pull request con `./gradlew lintDebug testDebugUnitTest` (lint trata los avisos como errores).

| Pruebas | Qué cubren |
|---|---|
| `<Game>Test` (una o más por juego: `SudokuEngineTest`, `ChessTest`, `FarmTest`, `PinballTest`…) y `PuzzleGeneratorsTest` | Reglas, garantías de los generadores (solución única o siempre con solución), velocidad y corrección de la IA, compatibilidad de los guardados |
| `<Game>UiTest` (Robolectric) | La pantalla de cada juego: toques, turnos, diálogos, las jugadas del ordenador, por turnos |
| `AppFlowTest`, `SetupTest`, `OpenLastGameTest`, `DeleteSaveTest`, `MatchAndClockTest`, `ClockAndRestartUiTest` | Guardar y recuperar, guardado dañado, persistencia de ajustes, la configuración inicial, "¿continuar?", series y reloj |
| `ZoomableBoardPanTest`, `OneFingerPanUiTest`, `ZoomOpeningUiTest` | Zoom con dos dedos, zoom con una mano, desplazamiento con un dedo y tableros que se abren ya ampliados |
| `TutorialTest`, `HowToTest` | Cada lección se juega hasta el final; cada página de Aprende a jugar existe en los 10 idiomas |
| `TranslationsTest`, `DictionarySizeTest`, `GameLanguagesTest`, `LanguageFallbackTest` | Todas las claves traducidas, marcadores idénticos, tamaños de los diccionarios, juegos limitados a algunos idiomas |
| `SaveSizeTest`, `PixelArtTest`, `CatalogTest` | Tamaños de los guardados, dibujos de píxeles, la lista de juegos |
| `ScreenshotTest` (opcional: `./gradlew screenshots`) | Dibuja todas las pantallas y juegos en `docs/screenshots` |
| `AiBenchmarkTest`, `EasternBenchmarkTest` (opcional) | Las tablas de benchmarks de arriba |
| `PlayAssetsTest` (opcional) | Los gráficos de Google Play |
