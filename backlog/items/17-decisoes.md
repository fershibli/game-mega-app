# 17 — Decisões que esperam a dona do produto

Ninguém implementa nada daqui sem a resposta dela.

1. **Tutorial:** quais jogos ganham lição em seguida (item 08). **Decidido:** todos. Os jogos que já existem ganham a lição em lotes; todo jogo novo já vem com lição interativa (regra em `rules/07-pronto.md`).
2. **Tempo nos jogos contra o relógio:** guardar o tempo restante ao continuar uma partida salva?
3. **Configuração inicial:** mostrar só para quem instala o app do zero, ou também para quem já usa? (Hoje aparece uma vez para todos.)
   **Decidido:** só para quem instala o app do zero. Quem atualiza não vê a configuração inicial, porque já conhece o app.
4. **Atalho:** botão "Jogar como da última vez" na tela de apresentação do jogo, para encurtar os toques.
   **Decidido:** não. Essa tela já tem botões demais. Nada a implementar.
5. **Zoom:** o "abrir ampliado" do Mahjong deve valer também no Kakuro, no Sudoku assassino e no Nonograma?
6. **Mahjong:** um tabuleiro menor, com peças realmente grandes?
7. **Trocadilhos:** quando começar a revisão (item 15).
8. **Dicionários:** espanhol neutro ou da Espanha; palavras russas só no plural (item 15).
9. **Versão estável:** quando levar a `stag` para a `main`. Isso fecha a issue #36 (Palavras cruzadas) e marca a versão como estável.
10. **Mahjong "Catching Tortoise":** mandar o link das regras (item 09).
11. **Regra de projeto: adaptar saves antigos** (proposta do autor da issue [#111](https://github.com/fershibli/game-mega-app/issues/111)): quando o código evoluir e divergir dos saves, sempre adaptar o save priorizando a jogabilidade e o funcionamento (manter o estado do jogo, como a Fazenda faz no [item 21](21-fazenda-versao-do-save.md)), sem parecer que houve uma cisão nem que a pessoa foi prejudicada. **Decidido: sim**, virou regra em [`rules/03-codigo.md`](../../rules/03-codigo.md) ("Saves antigos são adaptados, nunca descartados").
12. **Jornada: menu de status** (issue [#98](https://github.com/fershibli/game-mega-app/issues/98)): ainda em conversa, **sem item no backlog**. A proposta é uma ficha ao tocar no personagem (retrato e história, equipamento, números, magias) e três modos (simplificado, clássico e avançado, sempre a mesma história, com camadas por cima). Perguntas em aberto: (a) o modo é escolhido ao criar o herói e pode mudar depois, como a dificuldade? (b) no clássico, quais atributos entram, e o carisma entra? (c) no mapa andável do avançado, inimigos visíveis, batalhas aleatórias ou as duas? (d) começar o mapa pela Floresta como região piloto? (e) quem escreve as biografias dos personagens (Bento, Lia, Iara, Zeca, Tito e Dora)? Ordem sugerida de entrega: simplificado, clássico, avançado.
