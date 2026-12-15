# 08 — Lições do tutorial interativo para outros jogos

**Hoje** a Paciência, a Jornada, o Buraco, o Sudoku, o Mahjong, as Damas e as Palavras cruzadas têm lição interativa (`games/solitaire/SolitaireTutorial.kt`, `games/journey/JourneyTutorial.kt`, `games/buraco/BuracoTutorial.kt`, `games/sudoku/SudokuTutorial.kt`, `games/mahjong/MahjongTutorial.kt`, `games/checkers/CheckersTutorial.kt`, `games/crossword/CrosswordTutorial.kt`, com `TutorialGuide`, `LocalTutorial`, `TutorialScreen` e `games/Tutorials.kt`). Os outros jogos têm só o texto "Aprenda a jogar". O próximo lote sugerido é Xadrez, Gamão e Reversi (tabuleiro).

Jogos contra o computador (como as Damas): na lição, o computador responde com o primeiro lance legal, e a posição é montada para que esse lance seja o que a legenda diz (`LessonPositionsTest`). Jogos de palavras (como as Palavras cruzadas): `Tutorial.state` recebe o idioma do jogo, e as palavras e dicas da lição saem do dicionário daquele idioma.

**Decidido (17.1): todos os jogos ganham lição interativa.**
- **Jogos que já existem:** a lição é feita de forma retroativa, **em lotes** (2 ou 3 jogos por PR), por causa da quantidade de jogos. Sugestão de ordem para os primeiros lotes: Buraco, Sudoku, Mahjong, Damas, Palavras cruzadas; depois os demais, agrupando jogos parecidos (cartas, tabuleiro, quebra-cabeças, ação calma).
- **Jogos novos:** já entram com a lição interativa no mesmo PR (regra em [`rules/07-pronto.md`](../../rules/07-pronto.md)).

## Como fazer cada lição
- Seguir a Paciência: frases curtas, uma por passo; uma mão mostra o movimento e depois é a vez da pessoa; só o alvo responde; depois de dois toques fora do alvo, a mão mostra onde tocar.
- Cada lição tem um tabuleiro preparado (estado fixo), entre 8 e 12 passos, e textos nos 10 idiomas (`strings_tutorial.xml`).
- Testes como o `TutorialTest`, inclusive o duplo toque em "Próximo", que não deve pular passos (um bug já corrigido).
