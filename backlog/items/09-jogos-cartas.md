# 09 — Jogos novos de cartas

Aprovados. Feito: Dominó (PR #199) e Canastra (PR #208). Em andamento: Tranca (branch `clean-authorship/project-thread-jdqf3v`); os outros não começados. Cada jogo é um PR próprio. Reaproveitar `games/cards/` (cartas, baralho, desenho), o motor de truques (`games/tricks/`) e o `Handoff` para revezar o celular.

| Jogo | Notas |
|---|---|
| Tranca | Rummy brasileiro parecido com o Buraco: reaproveitar boa parte do motor do Buraco (`games/buraco/`); as diferenças são as trancas (3 pretos), os curingas e a contagem. **Em andamento:** usa a mesa e o placar do Buraco (`games/cards/RummyTable.kt`); regras mais comuns no Brasil: sequências do 4 ao Ás ou trincas, o 2 sempre curinga (um por jogo), 3 vermelho baixa sozinho e vale ±100 pela canastra, 3 preto tranca o lixo, lixo só com a carta de cima num jogo na hora; uma mão por partida, a 2 ou 4 em duplas |
| Canastra | Canastra clássica (2 baralhos com curingas, canastras de 7). **Feito (PR #208):** duas regras à escolha antes da partida. A brasileira é a padrão: sequências do mesmo naipe, sem coringas, um 2 curinga por jogo, lixo livre (só um 2 em cima tranca), morto só para quem já tem canastra, canastra limpa para bater. A clássica é a internacional: jogos do mesmo valor, 4 coringas, abrir com 50 pontos, lixo congelado, 3 vermelhos e pretos. Uma mão por partida, a 2 ou 4 em duplas. Ficaram de fora o samba (3 baralhos), o prêmio por bater de mão escondida e a partida em várias mãos |
| 8 maluco | Descarte por naipe ou número; o 8 muda o naipe. De 2 a 4 jogadores |
| Durak | Jogo russo de ataque e defesa, com trunfo; de 2 a 4 |
| Hanafuda | Koi-koi com as 48 cartas de flores, desenhadas em Canvas (sem copiar arte de ninguém) |
| Dominó | Dominó comum, para 2 ou 4 (em duplas); peças grandes. **Em andamento:** 28 peças, com monte para comprar a 2, em duplas sem monte a 4; quem bate (ou tem menos pontos no jogo fechado) marca os pontos da mão do outro lado; meta de 50 pontos |
| Mahjong de 4 jogadores | Mahjong de mesa (não o paciência que já existe). Regras de "Riichi" simplificadas, ou o estilo chinês clássico |
| Mahjong "Catching Tortoise" | **Bloqueado:** a dona do produto vai mandar o link das regras |

Para cada jogo: computador com 3 níveis que nunca olha cartas escondidas, revezar o celular quando fizer sentido, "Aprenda a jogar" nos 10 idiomas, capturas e testes de regras.
