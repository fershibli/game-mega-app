# Mili Games — Guía de uso

🌐 [English](../en/user-guide.md) · [Português](../pt-BR/user-guide.md) · **Español** · [Français](../fr/user-guide.md) · [Italiano](../it/user-guide.md) · [Deutsch](../de/user-guide.md) · [Русский](../ru/user-guide.md) · [日本語](../ja/user-guide.md) · [中文](../zh-CN/user-guide.md) · [العربية](../ar/user-guide.md)

Esta guía está escrita para quienes juegan y para los familiares que les preparan el teléfono.

## Contenido

1. [Instalación](#instalación)
2. [Cómo moverse por la aplicación](#cómo-moverse-por-la-aplicación)
3. [Jugar juntos en un mismo teléfono](#jugar-juntos-en-un-mismo-teléfono)
4. [Guardado automático y "¿continuar?"](#guardado-automático-y-continuar)
5. [Zoom](#zoom)
6. [Ajustes](#ajustes)
7. [Accesibilidad](#accesibilidad)
8. [Todos los juegos](#todos-los-juegos)
9. [Los juegos](#los-juegos)
   - [Sudoku](#sudoku) · [Solitario](#solitario) · [Buraco](#buraco) · [Backgammon](#backgammon) · [Mahjong](#mahjong)
   - [Reversi](#reversi) · [Crucigrama](#crucigrama) · [Tuberías](#tuberías) · [Une los colores](#une-los-colores) · [Puntos](#puntos)
10. [Preguntas frecuentes](#preguntas-frecuentes)

---

## Instalación

Mili Games no está en una tienda de aplicaciones; se instala desde su página de GitHub. Es seguro siempre que lo descargues de la página oficial indicada abajo.

1. En el teléfono Android, abre el navegador y entra en **https://github.com/fershibli/game-mega-app/releases**.
2. En la versión más reciente, toca **`MiliGames-vX.Y.Z.apk`** para descargarlo.
3. Abre el archivo descargado (desde la notificación o desde la aplicación *Archivos / Descargas*).
4. Puede que Android diga que el navegador "no tiene permiso para instalar aplicaciones desconocidas". Toca **Ajustes**, activa **Permitir de esta fuente**, vuelve y toca **Instalar**.
5. Listo: el icono de **Mili Games** (una carta, un dado, un sudoku y dos fichas) aparece junto a tus otras aplicaciones.

**Para actualizar:** descarga el APK más nuevo e instálalo encima del anterior. Los ajustes se conservan.

**Comprobación opcional:** cada versión incluye un `SHA256SUMS.txt`. Un familiar que sepa de informática puede compararlo con el archivo (`sha256sum MiliGames-*.apk`) para asegurarse de que no se ha modificado.

Requisitos: Android 7.0 o posterior, unos 5 MB libres. La aplicación nunca necesita internet.

## Cómo moverse por la aplicación

La primera vez que se abre tras una instalación nueva (no tras una actualización), la aplicación hace unas pocas preguntas rápidas, una por pantalla (tamaño del texto, qué mano usas, cómo se listan los juegos, fondo claro u oscuro, dificultad). Cada respuesta se aplica al momento, **Omitir** deja todo como está, y **Configuración inicial**, al final de los ajustes, vuelve a hacer las preguntas.

Después, la aplicación solo tiene tres tipos de pantalla.

1. **Elige tu juego.** Una cuadrícula de imágenes, dos por fila. Cada imagen *es* el juego (un sudoku, cartas, un tablero de backgammon…), con su nombre en una franja suave abajo. Un nombre demasiado largo para la franja termina en "…": toca y mantén la imagen para leer el resto. La lista se desplaza sin fin en ambos sentidos: si sigues bajando, los juegos vuelven a aparecer. Toca una imagen para elegirla.
2. **La página del juego.** La imagen del juego con una frase sobre él y **Aprende a jugar**, que abre la página completa de reglas (en los juegos que tienen lección, como el Solitario, primero enseña en el propio tablero: una mano muestra cada jugada y luego te toca probar). Debajo, en la misma página, vienen las preguntas que tiene el juego, cada una con una fila de botones grandes: con qué reglas jugar, **¿Cómo quieres jugar?** (con el ordenador, o personas por turnos en este teléfono), la dificultad (**Fácil / Medio / Difícil**; el puzle de bloques tiene además **Muy difícil**), **¿Cuántos en la mesa?**, la duración de la serie o el límite de tiempo. Lo que elegiste la última vez que jugaste a ese juego ya está seleccionado, así que basta con tocar **Jugar** para empezar; para cambiar algo, toca antes otro botón. Un juego al que nunca has jugado empieza con tu dificultad predeterminada. **Volver** regresa a la lista. Cuando hay más de lo que cabe en la pantalla, la parte de abajo de la página se desvanece con una flecha hacia abajo: desliza la página hacia arriba para ver el resto. La flecha desaparece al llegar al final.
3. **El juego.** El nombre del juego está arriba y el **engranaje ⚙** en la esquina superior derecha, exactamente donde estaba en la primera pantalla. Los botones del juego (deshacer, pista…) están abajo, cerca del pulgar.

El **engranaje** abre los ajustes. Dentro de un juego, los ajustes muestran además tres botones grandes abajo:

- **Volver al juego**: cierra los ajustes.
- **Nuevo juego**: empieza otra partida del mismo juego (pide confirmación).
- **Menú principal**: vuelve a la lista de juegos. La partida queda guardada: abre el juego otra vez para seguir donde lo dejaste.

El botón o gesto **Atrás** del teléfono, dentro de un juego, abre (o cierra) los ajustes, así nadie sale de una partida por error.

## Jugar juntos en un mismo teléfono

Algunos juegos se pueden jugar entre personas sentadas juntas, por turnos en el mismo teléfono: en la página del juego, en **¿Cómo quieres jugar?**, elige **Por turnos en este teléfono** (en una tableta: *Por turnos en esta tableta*). Nadie juega contra el ordenador, así que no se pregunta la dificultad. Entre turnos la pantalla dice quién juega ahora; el tablero nunca gira. **Deshacer** devuelve una jugada. Juegos: Reversi, Damas, Ajedrez, Backgammon, Ajedrez chino, Ajedrez coreano, Shogi, Go, Cinco en raya, Cuatro en línea, Juego del molino, Mancala, Parchís. En el Backgammon cada uno tira sus dados; el Parchís es para 2 a 4 personas, y en la página del juego también pregunta **¿Cuántos en la mesa?**

Los juegos de cartas también se pueden jugar así: Buraco (canasta), Cacheta (rummy), Truco brasileño, Sueca (triunfo), Brisca, Corazones, Escoba, Tranca (canasta) y Canasta, y además Dominó, Camino de la vida y Batalla naval. En ellos, la pantalla entre turnos oculta las cartas, las fichas o los barcos de cada jugador hasta que la siguiente persona toca el botón.

## Guardado automático y "¿continuar?"

Cada jugada se guarda al instante en el teléfono. Si la aplicación se cierra —sin querer, por una llamada, porque se acabó la batería— la próxima vez que se abra irá al menú principal, donde la partida espera marcada con ▶. Si **Abrir en el último juego** está activado en Ajustes (empieza desactivado), irá directamente a esa partida y preguntará:

> **¡Qué bueno verte de nuevo!** Tienes una partida de *Sudoku* sin terminar. ¿Quieres seguir donde lo dejaste o volver al menú principal?

- **Seguir jugando**: todo queda exactamente como estaba, incluido el turno del ordenador si estaba jugando.
- **Menú principal**: va a la lista de juegos; la partida sigue guardada.

Cada juego guarda su propia partida sin terminar: puedes dejar un sudoku a medias, jugar al solitario y volver después. En la lista, el juego con una partida sin terminar lleva una pequeña marca ▶; al tocarlo, la aplicación pregunta si quieres seguir (**Seguir jugando**) o empezar de nuevo (**Nuevo juego**). Una partida terminada (ganada o perdida) no se guarda. Una partida guardada ocupa unos pocos kilobytes: todos los juegos dejados a medias a la vez ocupan menos que una foto.

## Zoom

Todos los tableros se pueden ampliar.

- **Zoom con dos dedos** (activado de serie): pon dos dedos sobre el tablero y sepáralos para ampliar; júntalos para reducir. Mueve el tablero ampliado con dos dedos. Un dedo siempre juega con normalidad.
- Mientras hay zoom aparece en la esquina inferior un botón (cuatro esquinas) para **volver al tamaño normal**.
- **Un dedo también lo mueve.** En Kakuro, Sudoku de sumas y Mahjong, que se juegan solo con toques, arrastra un dedo para mover el tablero ampliado; un toque sigue jugando. En el Nonograma, donde arrastrar pinta casillas, arrastra un dedo empezando por los números de las pistas o fuera de la cuadrícula para mover el tablero; arrastrar sobre la cuadrícula sigue pintando.
- Algunos juegos se abren **ya ampliados** cuando el **Tamaño de piezas y botones** pasa del 100 % (Kakuro, Sudoku de sumas, Nonograma y Mahjong), cada uno mirando el lugar donde conviene empezar. Las tres primeras veces que cada uno se abre así, la pantalla se oscurece unos segundos y una manita muestra cómo mover el tablero, con un dedo (Kakuro, Sudoku de sumas y Mahjong) o con dos dedos (Nonograma); con el zoom con dos dedos desactivado, la manita del Nonograma arrastra un dedo sobre los números de las pistas. Toca la pantalla para quitar el aviso.
- En el **modo una mano** no hacen falta dos dedos; ver más abajo. El aviso también aparece ahí, con un dedo.

## Ajustes

| Ajuste | Qué hace |
|---|---|
| **Idioma** | English, Português, Español, Français, Italiano, Deutsch, Русский, 日本語, 中文, العربية, o "El mismo del teléfono". Cambia toda la aplicación, también las palabras del crucigrama. |
| **Tamaño del texto** | Del 80 % al 160 % del tamaño normal. |
| **Tamaño de piezas y botones** | Del 80 % al 160 %. Agranda teclados numéricos, teclados de letras, las cartas de tu mano y otros controles. Los tableros siempre ocupan la pantalla; usa el zoom para agrandarlos más. Kakuro, Sudoku de sumas, Nonograma y Mahjong se abren ya ampliados con este tamaño. En el Mahjong, el dibujo de cada ficha también crece con este tamaño. |
| **Colores** | *Normal* (suave, contraste medio) · *Alto contraste* (colores fuertes, bordes gruesos) · *Para daltonismo* (colores que se siguen distinguiendo, con formas dibujadas en las piezas y baraja de cuatro colores). |
| **Modo oscuro** | Fondo oscuro. Cada modo de color tiene su propia versión oscura. |
| **Zoom con dos dedos** | Activa o desactiva el zoom y el desplazamiento con dos dedos. |
| **Modo zurdo** | Lleva los botones principales, el engranaje y el mazo del Solitario al lado izquierdo. |
| **Modo una mano** | El engranaje se convierte en una burbuja flotante cerca del pulgar que, tras unos segundos, se esconde a medias en el borde (tócala una vez para sacarla y otra para abrir los ajustes; arrástrala arriba o abajo). El zoom funciona con un dedo: |
| ↳ *Doble toque* | Toca dos veces para acercar: 2×, luego 3×, luego vuelve a lo normal. Toca dos veces **y arrastra** para moverte. |
| ↳ *Mantener y girar* | Mantén el dedo hasta que el teléfono vibre y dibuja círculos: en sentido horario acerca, en sentido antihorario aleja. Toca dos veces y arrastra para moverte; toca dos veces para volver a lo normal. |
| **Dificultad predeterminada** | El nivel elegido para un juego al que aún no has jugado; después, cada juego guarda el último nivel que elegiste. |
| **Mostrar el nombre de los juegos** | Activado al principio: cada imagen lleva el nombre del juego en una franja suave abajo, y un nombre demasiado largo termina en "…". Desactivado: solo las imágenes. Activado, eliges cuándo se desplazan los nombres largos, como un letrero: |
| ↳ *Al tocar y mantener* | Cuando tocas y mantienes el juego (la primera opción). |
| ↳ *Al dejar de desplazar la pantalla* | Cuando dejas de desplazar la lista: los nombres largos en pantalla se desplazan una vez, uno tras otro, en orden de lectura. |
| ↳ *Siempre* | Mientras la lista está quieta: los nombres largos en pantalla se turnan, de uno en uno. Con las animaciones desactivadas, los nombres solo se desplazan al mantener el dedo. |
| **Abrir en el último juego** | Desactivado al principio. Activado: al abrir la aplicación vuelve al juego que dejaste y pregunta si quieres seguir. Desactivado: se abre en el menú principal. Tus partidas se guardan de todas formas y se pueden seguir desde la lista. |
| **Acerca de** | Versión, aviso de privacidad, enlace a este proyecto, **Restablecer ajustes predeterminados** y, al final del todo, **Por qué existe Mili Games**: por qué la app es y será siempre gratis y sin anuncios, cómo se hizo (con la ayuda de Claude, sin ninguna IA dentro de la app) y un enlace al código fuente. |
| **Borrar la partida guardada de …** | Último elemento de los ajustes, en rojo; solo aparece al abrir los ajustes dentro de un juego que tiene una partida guardada. Pregunta tres veces: un aviso de que no hay vuelta atrás (**Entendido** / **Cancelar**), una confirmación (**Sí, borrar** / **No, cancelar**) y una barra de 4 segundos con **Interrumpir**. Interrumpir, o salir de cualquiera de las tres, no borra nada; cuando la barra se llena, solo se borra la partida guardada de ese juego y vas al menú principal. |

La lista de ajustes empieza bastante abajo en la pantalla, y cualquier opción se puede desplazar hacia el pulgar.

**Juegos en otros idiomas.** Algunos juegos no funcionan en todos los idiomas (un pasatiempo que cambia letras, por ejemplo, necesita un alfabeto). Siguen en la pantalla de inicio; al abrir uno que no está disponible en tu idioma, Mili Games te lo avisa primero y muestra un botón grande por cada idioma del juego, además de **Cancelar**. El juego (sus reglas y sus textos) se juega entonces en el idioma que elijas, y el resto de la aplicación sigue en el tuyo. El idioma elegido aparece primero la próxima vez, y una partida guardada siempre continúa en el idioma en que empezó.

## Accesibilidad

Pensada para personas mayores:

- **Objetivos grandes**: los botones miden al menos 56 dp (unos 9 mm) de alto, más de lo que recomienda Android.
- **Letra grande de serie**, ajustable hasta el 160 %, además del tamaño de letra del propio teléfono.
- **No hace falta leer para elegir un juego**, pero cada imagen tiene un nombre hablado para **TalkBack**.
- **Pensada para el pulgar**: acciones abajo, reflejadas en el modo zurdo, engranaje flotante en el modo una mano.
- **Nunca solo el color**: en los modos Alto contraste y Para daltonismo, las piezas llevan formas (círculo, cuadrado, triángulo…), las cartas usan cuatro colores de palo y los bordes son más gruesos.
- **Indulgente**: deshacer ilimitado en la mayoría de los juegos, pistas en todos, sin cronómetros, fichas bloqueadas del Mahjong oscurecidas, jugadas posibles resaltadas en Reversi y Backgammon.
- **Tranquila**: sin sonidos, sin parpadeos, sin anuncios, sin ventanas inesperadas.

---

## Todos los juegos

Son 66 juegos, en los mismos grupos que en la pantalla de inicio. Cada nombre abre la página Aprende a jugar del juego, la misma que muestra la aplicación.

- **Cartas (13):** [Solitario](games/solitaire.md) · [Buraco (canasta)](games/buraco.md) · [Cacheta (rummy)](games/cacheta.md) · [Truco brasileño](games/truco.md) · [Solitario Spider](games/spider.md) · [Carta blanca](games/freecell.md) · [Pirámide](games/pyramid.md) · [Sueca (triunfo)](games/sueca.md) · [Brisca](games/bisca.md) · [Corazones](games/hearts.md) · [Escoba](games/escova.md) · [Tranca (canasta)](games/tranca.md) · [Canasta](games/canastra.md)
- **Juegos de mesa (15):** [Backgammon](games/backgammon.md) · [Reversi](games/reversi.md) · [Damas](games/checkers.md) · [Ajedrez](games/chess.md) · [Ajedrez chino](games/xiangqi.md) · [Ajedrez coreano](games/janggi.md) · [Shogi](games/shogi.md) · [Go](games/go.md) · [Cinco en raya](games/gomoku.md) · [Cuatro en línea](games/fourinrow.md) · [Parchís](games/ludo.md) · [Juego del molino](games/morris.md) · [Mancala](games/mancala.md) · [Batalla naval](games/battleship.md) · [Dominó](games/domino.md)
- **Rompecabezas (28):** [Sudoku](games/sudoku.md) · [Mahjong](games/mahjong.md) · [Crucigrama](games/crossword.md) · [Tuberías](games/pipes.md) · [Une los colores](games/connect.md) · [Puntos](games/dots.md) · [Cubo mágico](games/cube.md) · [Puzle de bloques](games/blocks.md) · [Gotas de color](games/pairs.md) · [Senku](games/pegs.md) · [Parejas](games/memory.md) · [Sigue los colores](games/sequence.md) · [Nonograma](games/nonogram.md) · [Kakuro](games/kakuro.md) · [Sudoku de sumas](games/killer.md) · [Sopa de letras](games/wordsearch.md) · [Anagramas](games/anagram.md) · [Palabra del día](games/dayword.md) · [Adivina la palabra](games/guessword.md) · [Criptograma](games/cryptogram.md) · [Laberinto](games/maze.md) · [Apaga las luces](games/lights.md) · [Empuja cajas](games/boxes.md) · [Une números](games/merge.md) · [Tangram](games/tangram.md) · [Aparcamiento](games/parking.md) · [Botellas de colores](games/bottles.md) · [Banderas del mundo](games/flags.md)
- **Juegos de destreza (5):** [Serpiente](games/snake.md) · [Pinball](games/pinball.md) · [Cruzar caminos](games/crossing.md) · [Aros en el agua](games/waterrings.md) · [Salta Gatito](games/platforms.md)
- **Pasatiempos (5):** [Mascotita](games/pet.md) · [Granja](games/farm.md) · [Camino de la vida](games/trail.md) · [Travesía](games/journey.md) · [Acuario](games/aquarium.md)

## Los juegos

### Sudoku

**Objetivo:** completar la cuadrícula de 9×9 para que cada fila, columna y cuadro de 3×3 tenga los números del 1 al 9 una sola vez.

**Cómo se juega:** toca una casilla y luego un número de abajo. La goma borra. **Notas** convierte el teclado en recordatorios pequeños (anotaciones a lápiz); al colocar un número, esa nota desaparece sola de la misma fila, columna y cuadro. **Pista** rellena la casilla seleccionada (o una cualquiera) con el número correcto. **Deshacer** vuelve atrás.

Ayudas: la fila, la columna y el cuadro de la casilla seleccionada se sombrean, los números iguales se resaltan y el botón de un número se apaga cuando ya están los nueve.

| Nivel | Números iniciales | Errores en rojo |
|---|---|---|
| Fácil | 40 | sí |
| Medio | 32 | sí |
| Difícil | 26 | solo conflictos de reglas |

Cada sudoku se genera nuevo y tiene exactamente **una** solución.

### Solitario

**Objetivo:** Klondike: llevar todas las cartas a las cuatro pilas de arriba, del As al Rey, una pila por palo.

**Cómo se juega:** basta con **tocar una carta**. Va al mejor sitio: a una pila de arriba si puede; si no, a una columna (colores alternos, un valor menos); si no, a una columna vacía (solo Reyes). Si no puede moverse, parpadea en rojo. Tocar una carta descubierta dentro de una columna la mueve junto con las que tiene encima. Toca el **mazo** (arriba a la derecha, o a la izquierda en el modo zurdo) para robar; cuando se acaba, tócalo para volver a darle la vuelta. **Pista** marca una jugada útil; **Terminar** aparece cuando todas las cartas están descubiertas y completa la partida por ti.

| Nivel | Robo | Vueltas al mazo |
|---|---|---|
| Fácil | 1 carta | ilimitadas |
| Medio | 3 cartas | ilimitadas |
| Difícil | 3 cartas | 3 |

### Buraco

Buraco brasileño para dos (tú contra el ordenador) o para cuatro por parejas (tú y un compañero del ordenador contra dos ordenadores), o por turnos en un solo teléfono. Reglas completas, el juego a cuatro y consejos: [Buraco](games/buraco.md).

**Cartas:** dos barajas de 52 cartas (104 cartas). **Todos los 2 son comodines.**

**Reparto:** 11 cartas para cada uno; dos montones extra de 11 cartas, los **muertos**, esperan a un lado; una carta empieza el **pozo** de descartes.

**Tu turno:**

1. **Roba** una carta del mazo **o toma todo el pozo** (botones de abajo, o toca el mazo o el pozo).
2. Si quieres, **baja escaleras**: selecciona 3 o más cartas del **mismo palo seguidas** (p. ej. 5♥ 6♥ 7♥) y pulsa **Nueva escalera**. El As puede ir abajo (A-2-3) o arriba (Q-K-A). Cada escalera puede llevar **un** comodín; un 2 del mismo palo en su propio sitio (A-2-3♥) cuenta como carta normal.
3. Si quieres, **añade cartas** a tus escaleras: selecciónalas y **toca la escalera**.
4. **Descarta** una carta (selecciónala y pulsa **Descartar**). El turno pasa al ordenador.

**Canasta:** una escalera de 7 cartas o más. **Limpia** (sin comodín) tiene borde dorado y vale 200; **sucia** (con comodín) tiene borde plateado y vale 100.

**Muerto:** la primera vez que te quedas sin cartas, recoges un muerto y sigues jugando.

**Cerrar ("bater"):** solo puedes quedarte sin cartas después de tener tu muerto (o si ya no queda ninguno) **y** con al menos una **canasta limpia**. La aplicación te avisa cuando una jugada no está permitida y por qué ("guarda una carta para descartar", "necesitas una canasta limpia").

**Final y puntuación:** la partida termina cuando alguien cierra o cuando se acaba el mazo.

| Concepto | Puntos |
|---|---|
| As en una escalera | 15 |
| 2 | 10 |
| 8, 9, 10, J, Q, K | 10 |
| del 3 al 7 | 5 |
| Canasta limpia | +200 |
| Canasta sucia | +100 |
| Cerrar | +100 |
| Cartas que quedan en la mano | se resta su valor |
| No haber recogido el muerto | −100 |

**Deshacer** retira todo lo que has bajado desde que robaste. Niveles del ordenador: *Fácil* juega sin mucho cuidado; *Medio* toma el pozo cuando le conviene, protege sus comodines y evita descartar cartas que encajan en tus escaleras; *Difícil* además valora el pozo entero, mantiene limpias sus canastas limpias y recuerda lo que has recogido.

### Backgammon

**Objetivo:** mover tus 15 fichas claras por el tablero hasta tu casa (puntos 1–6, abajo a la derecha) y sacarlas todas antes que el ordenador (fichas oscuras).

**Por turnos en este teléfono:** dos personas también pueden jugar una contra otra, sin el ordenador. El tablero nunca gira y la pantalla dice a quién le toca. Cada jugador tira sus propios dados.

El tablero es el tradicional, **horizontal**: puntos 13→24 arriba, 12→1 abajo (tu casa abajo a la derecha), la **barra** en el centro y la **bandeja** de fichas sacadas a la derecha (la tuya abajo). Pellizca para ampliar y moverte por el tablero. **Girar** pone el tablero de pie, llenando la pantalla con fichas más grandes: los puntos 12→1 bajan entonces por la columna izquierda (tu casa abajo a la izquierda), 13→24 por la derecha, la barra cruza el centro y la bandeja queda abajo. La aplicación recuerda tu elección.

**Cómo se juega:** toca **Tirar los dados**. Las fichas que pueden moverse se iluminan en **amarillo**; toca una y sus destinos posibles se iluminan en **verde**; toca el destino. Si una ficha solo tiene un destino posible, se mueve directamente. Cuando hayas usado todos los dados, toca **Listo**. **Deshacer** reinicia tu turno. Para sacar una ficha, toca la bandeja.

Se aplican todas las reglas habituales: hay que usar los dos dados si se puede (el mayor si solo se puede usar uno), los dobles se juegan cuatro veces, una ficha sola del rival puede ser capturada y va a la barra, y las fichas de la barra deben entrar primero. La victoria es un *gammon* (doble) si el perdedor no sacó ninguna ficha, y un *backgammon* (triple) si al perdedor aún le quedaba una ficha en la barra o en la casa del ganador. No hay cubo de doblaje.

Niveles del ordenador: *Fácil* a menudo hace una jugada al azar; *Medio* valora todas las jugadas posibles (carrera, puntos seguros, fichas expuestas, bloqueos, anclas); *Difícil* además mira una tirada por delante, promediando las 21 respuestas posibles.

### Mahjong

**Objetivo:** quitar todas las fichas en parejas iguales.

Una ficha está **libre** cuando no tiene ninguna ficha encima y su lado izquierdo **o** derecho está despejado. Toca dos fichas libres e iguales para quitarlas. Dos **flores** cualesquiera forman pareja, y dos **estaciones** cualesquiera también. Cada ficha de palo muestra en la esquina un pequeño número occidental (o E/S/W/N en los vientos), así que no hace falta leer chino.

En Fácil y Medio, las fichas **que no están libres se oscurecen**. **Pista** marca una pareja, **Deshacer** devuelve la última pareja, **Mezclar** reparte de nuevo las fichas que quedan cuando te atascas.

| Nivel | Fichas | Mezclas |
|---|---|---|
| Fácil | 48 (torre) | ilimitadas |
| Medio | 96 (fortaleza) | 3 |
| Difícil | 144 (tortuga clásica) | 1 |

Cada reparto se construye para que **siempre tenga solución**.

### Reversi

**Objetivo:** tener más fichas que el ordenador cuando el tablero se llene. Juegas con las fichas oscuras y empiezas tú.

Coloca una ficha de modo que una o más fichas del ordenador queden encerradas en línea recta entre tu ficha nueva y otra tuya: cambian a tu color. Las jugadas posibles se muestran como puntitos; la última jugada del ordenador lleva un punto rojo. Si alguien no puede jugar, pasa (la aplicación lo avisa).

**Pista** marca una buena jugada. **Deshacer** retira tu última jugada. Niveles: profundidad 1 con errores al azar / búsqueda de profundidad 3 / búsqueda de profundidad 6 que juega perfectamente los 12 últimos movimientos.

### Crucigrama

En cada partida se **genera un crucigrama nuevo** a partir de un diccionario de palabras cotidianas con pistas sencillas, en el idioma de la aplicación.

**Cómo se juega:** toca una casilla para elegir su palabra; vuelve a tocar la misma casilla para cambiar entre horizontal y vertical. La pista aparece abajo, entre ◀ y ▶ (palabra anterior / siguiente). Escribe con las letras de abajo: tras cada letra el cursor avanza. La goma borra una letra. **Pista** rellena la casilla seleccionada.

Las tildes se ignoran, como en los crucigramas impresos (É = E…); el español conserva la Ñ, el alemán escribe Ä Ö Ü ß como AE OE UE SS y el ruso escribe Ё como Е. En chino, cada casilla lleva un carácter; en japonés, un katakana, con los kana pequeños escritos en tamaño normal (ッ → ツ).

| Nivel | Cuadrícula | Cómo se escribe | Errores en rojo |
|---|---|---|---|
| Fácil | 9×9 (8×8 en chino y japonés), ~7 palabras (~6) | banco de letras (las de la palabra + 2 más) | sí |
| Medio | 11×11 (10×10), ~11 palabras (~9) | teclado completo con la distribución del idioma (chino y japonés: banco con 5 más) | sí |
| Difícil | 13×13 (12×12), ~16 palabras (~12) | teclado completo (chino y japonés: banco con 8 más) | no |

El teclado español incluye la Ñ; el francés usa AZERTY, el alemán QWERTZ, el ruso ЙЦУКЕН y los demás QWERTY.

### Tuberías

**Objetivo:** girar las piezas para que el agua de la fuente redonda del centro llegue a **todas** las piezas, sin ninguna tubería apuntando a la pared o a un lado cerrado.

Toca una pieza para girarla un cuarto de vuelta en sentido horario. Las piezas con agua se ponen azules; los extremos son pequeños depósitos que se llenan. **Pista** coloca bien una pieza equivocada. **Deshacer** revierte los giros. Cuadrícula: 5×5 / 7×7 / 9×9. El reto es un "árbol" de tuberías aleatorio, sin circuitos cerrados, y siempre tiene solución.

### Une los colores

**Objetivo:** dibujar líneas que unan cada pareja de puntos del mismo color. Las líneas no pueden cruzarse.

Pon el dedo en un punto y dibuja por las casillas (arriba, abajo, a los lados). Dibujar encima de otra línea la corta. Empieza sobre una línea para acortarla. **Pista** dibuja una línea correcta; **Borrar** elimina todas.

| Nivel | Tablero | Colores | Para ganar |
|---|---|---|---|
| Fácil | 5×5 | 4 | unir todos los colores |
| Medio | 7×7 | 6 | unir todos los colores y llenar todas las casillas |
| Difícil | 9×9 | 8 | unir todos los colores y llenar todas las casillas |

Los retos se generan cortando un camino aleatorio que recorre todo el tablero, así que todos se pueden llenar por completo.

### Puntos

**Objetivo:** cumplir los objetivos de arriba (por ejemplo, reunir 15 rojos, 15 azules y 15 verdes) antes de quedarte sin movimientos.

Desliza el dedo por **puntos vecinos del mismo color** (arriba, abajo, a los lados; al menos dos). Al levantar el dedo desaparecen y caen puntos nuevos desde arriba. **Cierra un cuadrado** (vuelve a un punto que ya está en tu línea) para eliminar **todos los puntos de ese color**: el tablero se ilumina cuando tienes un cuadrado. Los movimientos se ponen en rojo cuando quedan 3 o menos. Fácil: 6×6, 4 colores, 22 movimientos. Medio: 7×7, 5 colores, 20 movimientos. Difícil: 8×8, 5 colores, 18 movimientos, cuatro objetivos.

---

## Preguntas frecuentes

**¿Usa datos móviles o wifi?** No. La aplicación no tiene ningún permiso de internet; Android bloquea cualquier conexión.

**¿Recoge algún dato?** No. Los ajustes y la partida actual se guardan solo en el teléfono, en el almacenamiento privado de la aplicación. La copia de seguridad del propio Android (si la activaste) puede copiarlos a *tu* cuenta de Google.

**¿Por qué no está en Play Store?** Quizá lo esté en el futuro. De momento, las versiones se publican en GitHub con checksums.

**El texto es demasiado pequeño / grande.** Ajustes → Tamaño → Tamaño del texto. También se respeta el tamaño de letra del propio teléfono.

**¿Puedo jugar a dos juegos a la vez?** Sí. Cada juego guarda su propia partida en curso, así que puedes dejar un Sudoku a medias, jugar al Solitario y volver al Sudoku. Solo empezar una partida nueva del mismo juego sustituye a la guardada.

**¿El ordenador hace trampas?** No. El ordenador solo ve lo que vería una persona (su propia mano, la mesa, el pozo) y usa los mismos dados y barajados. Su código es abierto: ver [technical.md](technical.md#rivales-del-ordenador).

**He encontrado un problema o tengo una idea.** Abre una incidencia: https://github.com/fershibli/game-mega-app/issues
